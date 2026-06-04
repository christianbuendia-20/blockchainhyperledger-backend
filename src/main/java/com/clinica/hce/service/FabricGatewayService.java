package com.clinica.hce.service;

import com.clinica.hce.config.FabricProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.hyperledger.fabric.client.CommitException;
import org.hyperledger.fabric.client.Contract;
import org.hyperledger.fabric.client.EndorseException;
import org.hyperledger.fabric.client.Gateway;
import org.hyperledger.fabric.client.Network;
import org.hyperledger.fabric.client.Proposal;
import org.hyperledger.fabric.client.SubmitException;
import org.hyperledger.fabric.client.Transaction;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class FabricGatewayService {

    private final Gateway          gateway;
    private final FabricProperties fabricProperties;

    // ── Historiales ───────────────────────────────────────────────────────────

    public String registrarHistorial(
            String id,
            String pacienteId,
            String registroHash,
            String ipfsHash) {

        try {
            Contract contract = getContract();

            Proposal proposal = contract.newProposal("RegistrarHistorial")
                .addArguments(id, pacienteId, registroHash, ipfsHash)
                .build();

            Transaction transaction = proposal.endorse();
            String txId = transaction.getTransactionId();
            byte[] result = transaction.submit();

            log.info("[Fabric] Historial registrado — TxID: {} | respuesta: {}",
                txId, new String(result, StandardCharsets.UTF_8));

            return txId;

        } catch (Exception e) {
            throw new BlockchainException(
                "Error al registrar historial en Fabric [pacienteId=" + pacienteId + "]", e);
        }
    }

    public String consultarHistorial(String id) {
        try {
            byte[] result = getContract().evaluateTransaction("ConsultarHistorial", id);
            return new String(result, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new BlockchainException("Error al consultar historial en Fabric [id=" + id + "]", e);
        }
    }

    // ── Control de acceso ─────────────────────────────────────────────────────

    /**
     * Registra en el ledger que {@code doctorId} tiene permiso de lectura
     * sobre los historiales del paciente {@code pacienteId}.
     * Invoca la función GrantAccess del chaincode (transacción de escritura).
     */
    public void grantAccess(String pacienteId, String doctorId) {
        try {
            Proposal proposal = getContract().newProposal("GrantAccess")
                .addArguments(pacienteId, doctorId)
                .build();

            proposal.endorse().submit();

            log.info("[Fabric] Acceso otorgado — paciente={} doctor={}", pacienteId, doctorId);

        } catch (EndorseException e) {
            // El chaincode rechazó la transacción durante la simulación en el peer
            String detalles = e.getDetails().stream()
                .map(d -> "[" + d.getAddress() + " / " + d.getMspId() + "] " + d.getMessage())
                .collect(Collectors.joining(" | "));
            log.error("[Fabric] GrantAccess ENDORSEMENT FAILED — paciente={} doctor={} | chaincode: {}",
                pacienteId, doctorId, detalles);
            throw new BlockchainException("Chaincode rechazó GrantAccess — " + detalles, e);

        } catch (SubmitException e) {
            // El orderer rechazó la transacción ya endorsada
            String detalles = e.getDetails().stream()
                .map(d -> "[" + d.getAddress() + "] " + d.getMessage())
                .collect(Collectors.joining(" | "));
            log.error("[Fabric] GrantAccess SUBMIT FAILED — paciente={} doctor={} | orderer: {}",
                pacienteId, doctorId, detalles);
            throw new BlockchainException("Orderer rechazó GrantAccess — " + detalles, e);

        } catch (CommitException e) {
            // La transacción llegó al ledger pero con estado de validación fallido
            log.error("[Fabric] GrantAccess COMMIT FAILED — paciente={} doctor={} | txId={} código={}",
                pacienteId, doctorId, e.getTransactionId(), e.getCode());
            throw new BlockchainException(
                "GrantAccess no confirmada en el ledger [txId=" + e.getTransactionId() +
                ", código=" + e.getCode() + "]", e);

        } catch (Exception e) {
            throw new BlockchainException(
                "Error inesperado en GrantAccess [paciente=" + pacienteId +
                ", doctor=" + doctorId + "]", e);
        }
    }

    /**
     * Elimina del ledger el permiso de {@code doctorId} sobre el paciente.
     * Invoca RevokeAccess del chaincode (transacción de escritura).
     */
    public void revokeAccess(String pacienteId, String doctorId) {
        try {
            Proposal proposal = getContract().newProposal("RevokeAccess")
                .addArguments(pacienteId, doctorId)
                .build();

            proposal.endorse().submit();

            log.info("[Fabric] Acceso revocado — paciente={} doctor={}", pacienteId, doctorId);

        } catch (EndorseException e) {
            String detalles = e.getDetails().stream()
                .map(d -> "[" + d.getAddress() + " / " + d.getMspId() + "] " + d.getMessage())
                .collect(Collectors.joining(" | "));
            log.error("[Fabric] RevokeAccess ENDORSEMENT FAILED — paciente={} doctor={} | chaincode: {}",
                pacienteId, doctorId, detalles);
            throw new BlockchainException("Chaincode rechazó RevokeAccess — " + detalles, e);

        } catch (SubmitException e) {
            String detalles = e.getDetails().stream()
                .map(d -> "[" + d.getAddress() + "] " + d.getMessage())
                .collect(Collectors.joining(" | "));
            log.error("[Fabric] RevokeAccess SUBMIT FAILED — paciente={} doctor={} | orderer: {}",
                pacienteId, doctorId, detalles);
            throw new BlockchainException("Orderer rechazó RevokeAccess — " + detalles, e);

        } catch (CommitException e) {
            log.error("[Fabric] RevokeAccess COMMIT FAILED — paciente={} doctor={} | txId={} código={}",
                pacienteId, doctorId, e.getTransactionId(), e.getCode());
            throw new BlockchainException(
                "RevokeAccess no confirmada en el ledger [txId=" + e.getTransactionId() +
                ", código=" + e.getCode() + "]", e);

        } catch (Exception e) {
            throw new BlockchainException(
                "Error inesperado en RevokeAccess [paciente=" + pacienteId +
                ", doctor=" + doctorId + "]", e);
        }
    }

    /**
     * Consulta sin transacción si {@code doctorId} tiene acceso al paciente.
     * Invoca CheckAccess del chaincode (evaluate, no modifica el ledger).
     *
     * @return true si existe el permiso en el ledger, false en caso contrario.
     */
    public boolean checkAccess(String pacienteId, String doctorId) {
        try {
            byte[] result = getContract().evaluateTransaction("CheckAccess", pacienteId, doctorId);
            boolean tieneAcceso = Boolean.parseBoolean(
                new String(result, StandardCharsets.UTF_8).trim());

            log.debug("[Fabric] CheckAccess paciente={} doctor={} → {}",
                pacienteId, doctorId, tieneAcceso);

            return tieneAcceso;

        } catch (Exception e) {
            throw new BlockchainException(
                "Error al verificar acceso en Fabric [paciente=" + pacienteId +
                ", doctor=" + doctorId + "]", e);
        }
    }

    // ── Privados ──────────────────────────────────────────────────────────────

    private Contract getContract() {
        Network network = gateway.getNetwork(fabricProperties.getChannelName());
        return network.getContract(fabricProperties.getChaincodeName());
    }

    public static final class BlockchainException extends RuntimeException {
        public BlockchainException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
