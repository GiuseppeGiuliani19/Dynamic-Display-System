package com.example.securing_web;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Più di 5 accessi falliti di fila. La password provata non si salva mai. */
@Entity
@Table(name = "avvisi_accesso")
public class AvvisoAccesso {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "indirizzo", length = 45)
    private String indirizzo;

    @Column(name = "utente", length = 150)
    private String utente;

    @Column(name = "quando")
    private LocalDateTime quando;

    protected AvvisoAccesso() {
    }

    AvvisoAccesso(String indirizzo, String utente, LocalDateTime quando) {
        this.indirizzo = indirizzo;
        this.utente = utente;
        this.quando = quando;
    }

    public String getIndirizzo() {
        return indirizzo;
    }

    public String getUtente() {
        return utente;
    }

    public LocalDateTime getQuando() {
        return quando;
    }
}
