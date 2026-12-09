package tn.isims.oliveconnect.comptes.modele;

/** Responsable du pressoir : enregistre les réceptions. ⚠ Association ajoutée vers son Pressoir. */
public class ResponsablePressoir extends Utilisateur {

    /** ⚠ Pressoir dont il est responsable. */
    private Long pressoirId;

    public ResponsablePressoir() {
    }

    public ResponsablePressoir(String nom, String prenom, String login, String motDePasse, String email,
                               String telephone, Long pressoirId) {
        super(nom, prenom, login, motDePasse, email, telephone);
        this.pressoirId = pressoirId;
    }

    // ---------- Accesseurs ----------

    public Long getPressoirId() { return pressoirId; }
    public void setPressoirId(Long pressoirId) { this.pressoirId = pressoirId; }
}
