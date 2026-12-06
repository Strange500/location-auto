package fr.ecole.location.client;

import java.time.LocalDate;
import java.util.Locale;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Client {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private String numeroPermis;
    private String adresse;

    protected Client() {
    }

    Client(NouveauClient formulaire) {
        nom = formulaire.nom().strip();
        prenom = formulaire.prenom().strip();
        dateNaissance = formulaire.dateNaissance();
        numeroPermis = formulaire.numeroPermis().strip().toUpperCase(Locale.ROOT);
        adresse = formulaire.adresse().strip();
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
