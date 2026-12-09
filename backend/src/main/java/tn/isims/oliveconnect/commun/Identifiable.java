package tn.isims.oliveconnect.commun;

/**
 * Objet métier qui possède un identifiant unique (clé).
 * Les dépôts s'en servent pour ranger et retrouver les objets.
 */
public interface Identifiable {

    Long getId();

    void setId(Long id);
}
