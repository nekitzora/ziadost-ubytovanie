package sk.euba.ubyt.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;
import sk.euba.ubyt.domain.Kanal;
import sk.euba.ubyt.domain.Notifikacia;
import sk.euba.ubyt.domain.Ziadost;
import sk.euba.ubyt.repo.NotifikaciaRepository;

// S.07: v prototype sa správa neodosiela, iba sa zaznamená ako odoslaná zvoleným kanálom
@Service
@RequiredArgsConstructor
public class NotifikaciaService {

    private final NotifikaciaRepository notifikacie;

    public void odosli(Ziadost ziadost, String text, LocalDateTime cas) {
        for (Kanal kanal : ziadost.getStudent().getEfektivnyKanal().getKanaly()) {
            // Prototyp odoslanie iba simuluje, preto je výsledok vždy ODOSLANA.
            // UC.09 E1: pri nedostupnosti e-mailovej alebo push služby by sa zaznamenalo NEODOSLANA.
            notifikacie.save(new Notifikacia(ziadost, kanal, text, cas));
        }
    }
}
