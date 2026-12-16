package fr.ecole.location.commun.validation;

import java.util.Objects;

/**
 * Maillon d'une chaîne de responsabilité de validation (exercice 4 du TD).
 * Chaque étape vérifie une seule règle, puis passe la main à la suivante.
 * La première règle non respectée lève une {@link fr.ecole.location.commun.exception.RegleMetierException}
 * et interrompt la chaîne : les étapes suivantes ne sont pas exécutées.
 * <p>
 * Les étapes ne gardent aucun état propre à une requête : une chaîne peut être construite
 * une seule fois puis réutilisée.
 *
 * @param <T> type de l'objet validé
 */
public abstract class EtapeValidation<T> {
    private EtapeValidation<T> suivante;

    /**
     * Ajoute une étape en fin de chaîne.
     *
     * @return le premier maillon, pour enchaîner les appels
     */
    public EtapeValidation<T> puis(EtapeValidation<T> etape) {
        Objects.requireNonNull(etape, "L'étape suivante est obligatoire.");
        if (suivante == null) {
            suivante = etape;
        } else {
            suivante.puis(etape);
        }
        return this;
    }

    /** Vérifie cette règle, puis les suivantes dans l'ordre de la chaîne. */
    public final void valider(T objet) {
        Objects.requireNonNull(objet, "Impossible de valider un objet nul.");
        verifier(objet);
        if (suivante != null) {
            suivante.valider(objet);
        }
    }

    /** Vérifie la règle de cette étape et lève une exception métier si elle n'est pas respectée. */
    protected abstract void verifier(T objet);
}
