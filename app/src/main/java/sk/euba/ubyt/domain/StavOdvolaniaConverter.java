package sk.euba.ubyt.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class StavOdvolaniaConverter implements AttributeConverter<StavOdvolania, String> {

    @Override
    public String convertToDatabaseColumn(StavOdvolania s) {
        return s == null ? null : s.getNazov();
    }

    @Override
    public StavOdvolania convertToEntityAttribute(String v) {
        if (v == null) return null;
        for (StavOdvolania s : StavOdvolania.values()) {
            if (s.getNazov().equals(v)) return s;
        }
        throw new IllegalArgumentException("Neznáma hodnota stavu odvolania: " + v);
    }
}
