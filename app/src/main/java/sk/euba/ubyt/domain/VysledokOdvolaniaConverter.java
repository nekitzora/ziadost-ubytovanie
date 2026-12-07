package sk.euba.ubyt.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class VysledokOdvolaniaConverter implements AttributeConverter<VysledokOdvolania, String> {

    @Override
    public String convertToDatabaseColumn(VysledokOdvolania s) {
        return s == null ? null : s.getDb();
    }

    @Override
    public VysledokOdvolania convertToEntityAttribute(String v) {
        if (v == null) return null;
        for (VysledokOdvolania s : VysledokOdvolania.values()) {
            if (s.getDb().equals(v)) return s;
        }
        throw new IllegalArgumentException("Neznáma hodnota výsledku odvolania: " + v);
    }
}
