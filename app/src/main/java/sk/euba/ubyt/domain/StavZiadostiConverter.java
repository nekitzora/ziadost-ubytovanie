package sk.euba.ubyt.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class StavZiadostiConverter implements AttributeConverter<StavZiadosti, String> {

    @Override
    public String convertToDatabaseColumn(StavZiadosti s) {
        return s == null ? null : s.getNazov();
    }

    @Override
    public StavZiadosti convertToEntityAttribute(String v) {
        if (v == null) return null;
        for (StavZiadosti s : StavZiadosti.values()) {
            if (s.getNazov().equals(v)) return s;
        }
        throw new IllegalArgumentException("Neznáma hodnota stavu žiadosti: " + v);
    }
}
