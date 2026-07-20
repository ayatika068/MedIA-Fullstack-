package com.MedIA.backend.enums;

import java.util.Locale;

/** Types d'examens d'imagerie pris en charge par l'analyse IA. */
public enum TypeImageMedicale {
    RADIOGRAPHIE("radiographie"),
    RADIOGRAPHIE_MAIN("radiographie-main"),
    RADIOGRAPHIE_OSSEUSE("radiographie-osseuse"),
    SCANNER("scanner"),
    IRM("irm");

    private final String dossierStockage;

    TypeImageMedicale(String dossierStockage) {
        this.dossierStockage = dossierStockage;
    }

    public String getDossierStockage() {
        return dossierStockage;
    }

    public static TypeImageMedicale from(String valeur) {
        if (valeur == null || valeur.isBlank()) {
            throw new IllegalArgumentException("Veuillez choisir un type d'image.");
        }

        try {
            return valueOf(valeur.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(
                "Type d'image invalide. Choisissez : radiographie, radiographie de la main, scanner ou IRM."
            );
        }
    }
}
