package fr.ecole.location.client.model;

import java.time.LocalDate;
import java.util.Locale;

/**
 * Client du point de vue métier : aucune dépendance à JPA.
 * Le constructeur normalise la saisie (espaces retirés, permis en majuscules),
 * ce qui garantit que les vérifications d'unicité portent sur les valeurs stockées.
 */
public class Client {
    private final Long id;
    private final String nom;
    private final String prenom;
    private final LocalDate dateNaissance;
    private final String numeroPermis;
    private final String adresse;

    public Client(Long id, String nom, String prenom, LocalDate dateNaissance, String numeroPermis, String adresse) {
        this.id = id;
        this.nom = nom.strip();
        this.prenom = prenom.strip();
        this.dateNaissance = dateNaissance;
        this.numeroPermis = numeroPermis.strip().toUpperCase(Locale.ROOT);
        this.adresse = adresse.strip();
    }

    /** Client pas encore enregistré (sans identifiant). */
    public static Client nouveau(String nom, String prenom, LocalDate dateNaissance, String numeroPermis, String adresse) {
        return new Client(null, nom, prenom, dateNaissance, numeroPermis, adresse);
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public String getNumeroPermis() { return numeroPermis; }
    public String getAdresse() { return adresse; }

    public String getNomComplet() {
        return prenom + " " + nom;
    }
}
