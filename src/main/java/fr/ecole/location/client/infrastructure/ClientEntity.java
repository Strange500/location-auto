package fr.ecole.location.client.infrastructure;

import java.time.LocalDate;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Représentation de la table {@code client}. Ne sort jamais de la couche infrastructure. */
@Entity
@Table(name = "client")
public class ClientEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nom;
    private String prenom;
    private LocalDate dateNaissance;
    private String numeroPermis;
    private String adresse;

    protected ClientEntity() {
    }

    public ClientEntity(Long id, String nom, String prenom, LocalDate dateNaissance, String numeroPermis, String adresse) {
        this.id = id;
        this.nom = nom;
        this.prenom = prenom;
        this.dateNaissance = dateNaissance;
        this.numeroPermis = numeroPermis;
        this.adresse = adresse;
    }

    public Long getId() { return id; }
    public String getNom() { return nom; }
    public String getPrenom() { return prenom; }
    public LocalDate getDateNaissance() { return dateNaissance; }
    public String getNumeroPermis() { return numeroPermis; }
    public String getAdresse() { return adresse; }
}
