package com.clinica.hce.entity.converter;

import com.clinica.hce.util.AesEncryptionUtil;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

@Converter
@Component
public class EncryptedStringConverter implements AttributeConverter<String, String> {

    // JPA instancia este converter fuera del contexto de Spring.
    // La inyección estática via setter permite que ambas instancias
    // (la de Spring y la de JPA) compartan el mismo AesEncryptionUtil.
    private static AesEncryptionUtil encryptionUtil;

    @Autowired
    void inject(AesEncryptionUtil util) {
        EncryptedStringConverter.encryptionUtil = util;
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) return null;
        return encryptionUtil.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) return null;
        return encryptionUtil.decrypt(dbData);
    }
}
