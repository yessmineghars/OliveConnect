package tn.isims.oliveconnect.notifications.modele;

import java.time.LocalDateTime;
import tn.isims.oliveconnect.commun.Identifiable;

/**
 * Message pour un utilisateur (association « reçoit ») ; peut concerner une alerte (0..1).
 * Les notifications restent dans l'application (décision 8 : pas d'e-mail ni de SMS réel).
 * ⚠ Ajout : lue.
 */
public class Notification implements Identifiable {

    /** Identifiant unique. */
    private Long id;
    /** Utilisateur destinataire. */
    private Long destinataireId;
    /** Alerte concernée (association « concerne »), ou null. */
    private Long signalementId;
    /** Date et heure d'envoi. */
    private LocalDateTime dateEnvoi;
    /** Texte du message. */
    private String message;
    /** ⚠ Vrai quand le destinataire l'a lue. */
    private boolean lue;

    public Notification() {
    }

    /** UML : creer(destinataire, message). */
    public Notification(Long destinataireId, String message, LocalDateTime dateEnvoi) {
        this.destinataireId = destinataireId;
        this.message = message;
        this.dateEnvoi = dateEnvoi;
    }

    // ---------- Comportement métier ----------

    public void marquerLue() {
        this.lue = true;
    }

    // ---------- Accesseurs ----------

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getDestinataireId() { return destinataireId; }
    public void setDestinataireId(Long destinataireId) { this.destinataireId = destinataireId; }

    public Long getSignalementId() { return signalementId; }
    public void setSignalementId(Long signalementId) { this.signalementId = signalementId; }

    public LocalDateTime getDateEnvoi() { return dateEnvoi; }
    public void setDateEnvoi(LocalDateTime dateEnvoi) { this.dateEnvoi = dateEnvoi; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public boolean isLue() { return lue; }
    public void setLue(boolean lue) { this.lue = lue; }
}
