package tn.isims.oliveconnect.comptes.service;

import java.text.Normalizer;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tn.isims.oliveconnect.commun.ConflitException;
import tn.isims.oliveconnect.commun.Formats;
import tn.isims.oliveconnect.commun.ObjetIntrouvableException;
import tn.isims.oliveconnect.commun.RegleMetierException;
import tn.isims.oliveconnect.commun.StatutDemande;
import tn.isims.oliveconnect.comptes.depot.DepotDemandesInscription;
import tn.isims.oliveconnect.comptes.depot.DepotJournalComptes;
import tn.isims.oliveconnect.comptes.depot.DepotUtilisateurs;
import tn.isims.oliveconnect.comptes.modele.Administrateur;
import tn.isims.oliveconnect.comptes.modele.Agriculteur;
import tn.isims.oliveconnect.comptes.modele.ChefEquipe;
import tn.isims.oliveconnect.comptes.modele.DemandeInscription;
import tn.isims.oliveconnect.comptes.modele.JournalComptes;
import tn.isims.oliveconnect.comptes.modele.ResponsableCollecte;
import tn.isims.oliveconnect.comptes.modele.ResponsableLogistique;
import tn.isims.oliveconnect.comptes.modele.ResponsablePressoir;
import tn.isims.oliveconnect.comptes.modele.Utilisateur;
import tn.isims.oliveconnect.notifications.service.GestionnaireNotifications;
import tn.isims.oliveconnect.pressoirs.depot.DepotPressoirs;

/**
 * ⚠ Classe de contrôle ajoutée (paquetage « comptes et sécurité ») :
 * comptes (fiche 2.4.16), demandes d'inscription (fiche 2.4.1) et journal des opérations.
 * La connexion et le chiffrement des mots de passe arrivent au morceau 4d (Spring Security).
 */
@Service
public class GestionnaireComptes {

    private static final String MOTIF_EMAIL = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private final DepotUtilisateurs utilisateurs;
    private final DepotDemandesInscription demandesInscription;
    private final DepotJournalComptes journal;
    private final DepotPressoirs pressoirs;
    private final GestionnaireNotifications notifications;
    private final Clock horloge;
    /** BCrypt : transforme un mot de passe en empreinte impossible à inverser. */
    private final PasswordEncoder chiffreur;

    public GestionnaireComptes(DepotUtilisateurs utilisateurs, DepotDemandesInscription demandesInscription,
                               DepotJournalComptes journal, DepotPressoirs pressoirs,
                               GestionnaireNotifications notifications, Clock horloge, PasswordEncoder chiffreur) {
        this.chiffreur = chiffreur;
        this.utilisateurs = utilisateurs;
        this.demandesInscription = demandesInscription;
        this.journal = journal;
        this.pressoirs = pressoirs;
        this.notifications = notifications;
        this.horloge = horloge;
    }

    // ------------------------------------------------------------ comptes (2.4.16)

    public List<Utilisateur> lister() {
        return utilisateurs.lister();
    }

    public Utilisateur consulter(Long id) {
        return utilisateurs.trouverParId(id).orElseThrow(() -> new ObjetIntrouvableException("Compte", id));
    }

    public Utilisateur creerCompte(Long administrateurId, DonneesCompte d) {
        verifier(d, null);
        if (d.motDePasse() == null || !motDePasseFort(d.motDePasse())) {
            throw new RegleMetierException("Mot de passe trop faible : 8 caractères minimum, avec au moins une lettre et un chiffre.");
        }
        Utilisateur u = fabriquer(d.profil(), d.pressoirId());
        remplir(u, d);
        u.setMotDePasse(chiffreur.encode(d.motDePasse()));      // on ne garde que l'empreinte BCrypt
        u.setActif(true);
        utilisateurs.enregistrer(u);
        journaliser(administrateurId, "Création du compte (" + d.profil() + ")", d.login().trim());
        return u;
    }

    /**
     * Modification. Changer de profil = changer de sous-classe : un nouvel objet du bon type
     * remplace l'ancien, avec le même identifiant, le même mot de passe et le même état.
     */
    public Utilisateur modifierCompte(Long administrateurId, Long id, DonneesCompte d) {
        Utilisateur ancien = consulter(id);
        verifier(d, id);
        boolean changementProfil = !ancien.getProfil().equals(d.profil());
        if (changementProfil && estDernierAdmin(ancien)) {
            throw new RegleMetierException("Impossible : c'est le dernier administrateur actif.");      // E2
        }
        Utilisateur u = changementProfil ? fabriquer(d.profil(), d.pressoirId()) : ancien;
        if (changementProfil) {
            u.setId(id);
            u.setMotDePasse(ancien.getMotDePasse());
            u.setActif(ancien.isActif());
        }
        remplir(u, d);
        utilisateurs.enregistrer(u);
        journaliser(administrateurId, changementProfil ? "Changement de profil → " + d.profil() : "Modification du compte",
                u.getLogin());
        return u;
    }

    /** Désactiver / réactiver. E2 : le dernier administrateur actif ne peut pas être désactivé. */
    public Utilisateur basculerActif(Long administrateurId, Long id) {
        Utilisateur u = consulter(id);
        if (u.isActif() && estDernierAdmin(u)) {
            throw new RegleMetierException("Le dernier administrateur actif ne peut pas être désactivé.");
        }
        if (u.isActif()) {
            u.desactiver();
        } else {
            u.activer();
        }
        utilisateurs.enregistrer(u);
        journaliser(administrateurId, u.isActif() ? "Réactivation" : "Désactivation", u.getLogin());
        return u;
    }

    public boolean estDernierAdmin(Utilisateur u) {
        long adminsActifs = utilisateurs.rechercherParProfil("Administrateur").stream().filter(Utilisateur::isActif).count();
        return u instanceof Administrateur && u.isActif() && adminsActifs == 1;
    }

    // ------------------------------------------------------------ inscriptions (2.4.1)

    /** Dépôt public d'une demande : les administrateurs sont prévenus. */
    public DemandeInscription deposerInscription(DonneesInscription d) {
        if (d.nom() == null || d.nom().trim().length() < 2 || d.prenom() == null || d.prenom().trim().length() < 2) {
            throw new RegleMetierException("Le nom et le prénom doivent contenir au moins 2 caractères.");
        }
        if (d.telephone() == null || !d.telephone().matches("[2-9]\\d{7}")) {
            throw new RegleMetierException("Numéro tunisien de 8 chiffres attendu (ex. : 98123456).");
        }
        if (d.email() == null || !d.email().matches(MOTIF_EMAIL)) {
            throw new RegleMetierException("Adresse e-mail invalide.");
        }
        if (d.adresse() == null || d.adresse().trim().length() < 5) {
            throw new RegleMetierException("L'adresse doit contenir au moins 5 caractères.");
        }
        if (d.motDePasse() == null || !motDePasseFort(d.motDePasse())) {
            throw new RegleMetierException("Mot de passe trop faible : 8 caractères minimum, avec au moins une lettre et un chiffre.");
        }
        String email = d.email().trim();
        // E2 (fiche 2.4.1) : l'e-mail ou la CIN est déjà associé à un compte
        // (la CIN n'est connue que par les demandes ACCEPTÉES, qui ont créé un compte).
        boolean cinDejaInscrite = demandesInscription.rechercherParStatut(StatutDemande.ACCEPTEE).stream()
                .anyMatch(x -> Objects.equals(x.getCin(), d.cin()));
        if (utilisateurs.trouverParEmail(email).isPresent() || cinDejaInscrite) {
            throw new ConflitException("Un compte existe déjà avec cet e-mail ou cette CIN. Connectez-vous ; "
                    + "en cas d'oubli du mot de passe, contactez l'administrateur.", null);
        }
        // A1 (fiche 2.4.1) : une demande est déjà en attente → on indique son état au lieu d'en créer une 2e
        demandesInscription.rechercherParStatut(StatutDemande.EN_ATTENTE).stream()
                .filter(x -> x.getEmail().equalsIgnoreCase(email) || Objects.equals(x.getCin(), d.cin()))
                .findFirst()
                .ifPresent(x -> {
                    throw new ConflitException("Vous avez déjà une demande d'inscription en attente, déposée le "
                            + Formats.date(x.getDateDemande()) + ". L'administrateur va l'examiner.", x.getId());
                });
        DemandeInscription demande = new DemandeInscription(d.nom().trim(), d.prenom().trim(), d.cin(), d.telephone(),
                email, d.adresse().trim(), d.nbVergers(), d.localisationVergers(), LocalDate.now(horloge));
        demande.setMotDePasse(chiffreur.encode(d.motDePasse()));      // chiffré dès le dépôt de la demande
        demandesInscription.enregistrer(demande);
        notifications.notifierProfil("Administrateur",
                "Nouvelle demande d'inscription : " + demande.getPrenom() + " " + demande.getNom() + ".");
        return demande;
    }

    public List<DemandeInscription> demandesInscription() {
        return demandesInscription.lister();
    }

    /** Validation : un compte Agriculteur est créé, avec un identifiant généré et le mot de passe choisi à l'inscription. */
    public CompteCree validerInscription(Long administrateurId, Long demandeId) {
        DemandeInscription d = demandeInscription(demandeId);
        if (d.getStatut() != StatutDemande.EN_ATTENTE) {
            throw new RegleMetierException("Cette demande a déjà été traitée.");
        }
        utilisateurs.trouverParEmail(d.getEmail()).ifPresent(u -> {
            throw new ConflitException("L'e-mail " + d.getEmail() + " est déjà utilisé par un compte.", u.getId());
        });
        String login = genererLogin(d.getPrenom(), d.getNom());
        Agriculteur compte = new Agriculteur(d.getNom(), d.getPrenom(), login, d.getMotDePasse(), d.getEmail(), d.getTelephone());
        utilisateurs.enregistrer(compte);
        d.accepter(compte.getId(), LocalDateTime.now(horloge));
        demandesInscription.enregistrer(d);
        notifications.notifier(compte.getId(), "Bienvenue sur OliveConnect ! Commencez par enregistrer vos vergers dans « Mes vergers ».");
        journaliser(administrateurId, "Validation d'une inscription (Agriculteur)", login);
        return new CompteCree(compte, login, d.getEmail());
    }

    public DemandeInscription refuserInscription(Long administrateurId, Long demandeId, String motif) {
        DemandeInscription d = demandeInscription(demandeId);
        d.refuser(motif, LocalDateTime.now(horloge));
        demandesInscription.enregistrer(d);
        journaliser(administrateurId, "Refus d'une inscription", d.getPrenom() + " " + d.getNom());
        return d;
    }

    /** Identifiant libre construit à partir du prénom et du nom : « y.hammami », puis « y.hammami2 »… */
    public String genererLogin(String prenom, String nom) {
        String base = (prenom.trim().charAt(0) + "." + nom.trim()).toLowerCase();
        base = Normalizer.normalize(base, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")              // retire les accents (é → e)
                .replaceAll("[^a-z0-9.]", "");          // retire espaces et autres signes
        String login = base;
        int n = 2;
        while (utilisateurs.trouverParLogin(login).isPresent()) {
            login = base + n++;
        }
        return login;
    }

    // ------------------------------------------------------------ journal

    /** Ajoute une ligne au journal des opérations d'administration. */
    public void journaliser(Long administrateurId, String operation, String cible) {
        journal.enregistrer(new JournalComptes(LocalDateTime.now(horloge), administrateurId, operation, cible));
    }

    /** Le journal, la plus récente opération d'abord. */
    public List<JournalComptes> journal() {
        return journal.lister().stream().sorted(Comparator.comparing(JournalComptes::getDate).reversed()).toList();
    }

    // ------------------------------------------------------------ outils

    public static boolean motDePasseFort(String motDePasse) {
        return motDePasse.length() >= 8 && motDePasse.matches(".*[A-Za-z].*") && motDePasse.matches(".*\\d.*");
    }

    /** Règles du formulaire ; idIgnore = le compte modifié (il peut garder son login et son e-mail). */
    private void verifier(DonneesCompte d, Long idIgnore) {
        if (d.prenom() == null || d.prenom().isBlank() || d.nom() == null || d.nom().isBlank()) {
            throw new RegleMetierException("Le prénom et le nom sont obligatoires.");
        }
        if (d.login() == null || !d.login().trim().matches("[a-z0-9._-]{3,}")) {
            throw new RegleMetierException("Identifiant : 3 caractères minimum (minuscules, chiffres, point, tiret).");
        }
        utilisateurs.trouverParLogin(d.login().trim()).filter(u -> !u.getId().equals(idIgnore)).ifPresent(u -> {
            throw new RegleMetierException("Cet identifiant est déjà utilisé.");
        });
        if (d.email() == null || !d.email().trim().matches(MOTIF_EMAIL)) {
            throw new RegleMetierException("Adresse e-mail invalide.");
        }
        utilisateurs.trouverParEmail(d.email().trim()).filter(u -> !u.getId().equals(idIgnore)).ifPresent(u -> {
            throw new RegleMetierException("Cet e-mail est déjà utilisé par un autre compte.");     // E1
        });
        if (d.telephone() == null || !d.telephone().trim().matches("\\d{8}")) {
            throw new RegleMetierException("Le numéro doit contenir 8 chiffres.");
        }
        if ("ResponsablePressoir".equals(d.profil())
                && (d.pressoirId() == null || pressoirs.trouverParId(d.pressoirId()).isEmpty())) {
            throw new RegleMetierException("Choisissez le pressoir de ce responsable.");
        }
    }

    /** Crée un objet de la bonne sous-classe d'Utilisateur selon le profil choisi. */
    private static Utilisateur fabriquer(String profil, Long pressoirId) {
        return switch (profil == null ? "" : profil) {
            case "Agriculteur" -> new Agriculteur();
            case "ResponsableCollecte" -> new ResponsableCollecte();
            case "ChefEquipe" -> new ChefEquipe();
            case "ResponsableLogistique" -> new ResponsableLogistique();
            case "ResponsablePressoir" -> new ResponsablePressoir();
            case "Administrateur" -> new Administrateur();
            default -> throw new RegleMetierException("Profil inconnu : " + profil);
        };
    }

    private static void remplir(Utilisateur u, DonneesCompte d) {
        u.setPrenom(d.prenom().trim());
        u.setNom(d.nom().trim());
        u.setLogin(d.login().trim());
        u.setEmail(d.email().trim());
        u.setTelephone(d.telephone().trim());
        if (u instanceof ResponsablePressoir rp) {
            rp.setPressoirId(d.pressoirId());
        }
    }

    private DemandeInscription demandeInscription(Long id) {
        return demandesInscription.trouverParId(id)
                .orElseThrow(() -> new ObjetIntrouvableException("Demande d'inscription", id));
    }
}
