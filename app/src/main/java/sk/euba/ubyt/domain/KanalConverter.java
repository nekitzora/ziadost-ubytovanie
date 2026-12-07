package sk.euba.ubyt.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

@Converter(autoApply = true)
public class KanalConverter implements AttributeConverter<Kanal, String> {

    @Override
    public String convertToDatabaseColumn(Kanal s) {
        return s == null ? null : s.getNazov();
    }

    @Override
    public Kanal convertToEntityAttribute(String v) {
        if (v == null) return null;
        for (Kanal s : Kanal.values()) {
            if (s.getNazov().equals(v)) return s;
        }
        throw new IllegalArgumentException("Neznáma hodnota kanála notifikácií: " + v);
    }
}
