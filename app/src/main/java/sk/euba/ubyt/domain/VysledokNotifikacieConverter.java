package sk.euba.ubyt.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class VysledokNotifikacieConverter implements AttributeConverter<VysledokNotifikacie, String> {

    @Override
    public String convertToDatabaseColumn(VysledokNotifikacie s) {
        return s == null ? null : s.getNazov();
    }

    @Override
    public VysledokNotifikacie convertToEntityAttribute(String v) {
        if (v == null) return null;
        for (VysledokNotifikacie s : VysledokNotifikacie.values()) {
            if (s.getNazov().equals(v)) return s;
        }
        throw new IllegalArgumentException("Neznáma hodnota výsledku notifikácie: " + v);
    }
}
