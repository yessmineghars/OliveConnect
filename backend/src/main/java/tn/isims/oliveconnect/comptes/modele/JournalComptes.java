package tn.isims.oliveconnect.comptes.modele;

import java.time.LocalDateTime;
import tn.isims.oliveconnect.commun.Identifiable;

/** ⚠ Classe ajoutée : journal des opérations sur les comptes (exigence de la fiche 2.4.16). */
public class JournalComptes implements Identifiable {

    /** Identifiant unique. */
    private Long id;
    /** Date et heure de l'opération. */
    private LocalDateTime date;
    /** Administrateur qui a agi. */
    private Long administrateurId;
    /** Opération (création, désactivation…). */
    private String operation;
    /** Compte ou élément concerné. */
    private String cible;

    public JournalComptes() {
    }

    public JournalComptes(LocalDateTime date, Long administrateurId, String operation, String cible) {
        this.date = date;
        this.administrateurId = administrateurId;
        this.operation = operation;
        this.cible = cible;
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getDate() { return date; }
    public void setDate(LocalDateTime date) { this.date = date; }

    public Long getAdministrateurId() { return administrateurId; }
    public void setAdministrateurId(Long administrateurId) { this.administrateurId = administrateurId; }

    public String getOperation() { return operation; }
    public void setOperation(String operation) { this.operation = operation; }

    public String getCible() { return cible; }
    public void setCible(String cible) { this.cible = cible; }
}
