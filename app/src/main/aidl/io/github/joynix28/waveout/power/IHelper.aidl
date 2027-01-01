package io.github.joynix28.waveout.power;

// Ce que l'aide lancée par Shizuku sait faire, et rien d'autre : aucune commande libre.
interface IHelper {
    void destroy() = 16777114;
    /** Fait vibrer au maximum, même quand les vibrations du téléphone sont coupées. */
    void buzz(long millis) = 1;
    void still() = 2;
    /** Le mode « Ne pas déranger » : 0, coupé. */
    int quiet() = 3;
    void setQuiet(boolean on) = 4;
    /** Le son mono d'Android mélange haut et bas : 1, actif ; -1, inconnu. */
    int mono() = 5;
    void setMono(boolean on) = 6;
    /** La balance d'Android, de -1 à 1. */
    float balance() = 7;
    void setBalance(float value) = 8;
    /** L'état des sorties audio, tel qu'Android le voit. */
    String report() = 9;
}
