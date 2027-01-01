<div align="center">
  <img src="docs/images/icone.png" width="96" alt="Icône de WaveOut">
  <h1>WaveOut</h1>
  <p><b>Fait sortir l'eau et la poussière de vos haut-parleurs.</b><br>Une application Android libre, gratuite, sans publicité, sans compte et sans internet.</p>
  <p>
    <a href="https://github.com/joynix28/waveout-app/releases/latest"><img src="https://img.shields.io/github/v/release/joynix28/waveout-app?label=version&color=0A7FB0" alt="Version"></a>
    <img src="https://img.shields.io/badge/Android-9%20et%20plus-3DDC84?logo=android&logoColor=white" alt="Android 9+">
    <img src="https://img.shields.io/badge/langues-7-8A44D6" alt="7">
    <a href="LICENSE"><img src="https://img.shields.io/badge/licence-MIT-FFBE00" alt="MIT"></a>
    <a href="https://github.com/joynix28/waveout-app/releases"><img src="https://img.shields.io/github/downloads/joynix28/waveout-app/total?label=t%C3%A9l%C3%A9chargements&color=19B5D8" alt="Téléchargements"></a>
  </p>
  <p><a href="https://github.com/joynix28/waveout-app/releases/latest"><b>Télécharger l'APK</b></a> · <a href="#installer">Installer</a> · <a href="docs/science.md">La science</a> · <a href="CHANGELOG.md">Nouveautés</a> · <a href="README.en.md">English</a></p>
</div>

<img src="docs/images/fr/accueil.webp" alt="Trois écrans de WaveOut : l'accueil et sa goutte d'eau, une séance avec son chrono, et le labo">

## Haut-parleur vers le bas, et démarrez

- **16 programmes** : eau, éclaboussure, eau profonde, fines gouttes, poussière, grille bouchée, séchage, vibration seule… Chacun montre son tracé et dit pourquoi.
- **Le haut-parleur de votre choix** : bas, haut, écouteur d'appel, alterné, ou partout à la fois. L'écran affiche par où le son sort *vraiment*.
- **La durée**, de 5 secondes à 30 minutes, et un **chrono** visible dans l'application, la notification et les widgets.
- **Le volume, finement** : du murmure au maximum, même téléphone à fond. WaveOut monte le volume pour la séance, puis le remet.
- **Vos oreilles d'abord** : un casque est branché ? Le son s'arrête avant d'être fort.

<img src="docs/images/fr/reglages.webp" alt="Le choix du haut-parleur, la durée, le volume, et le labo">

## Le labo

De **20 à 20 000 Hz**, avec une molette, et le son change pendant qu'on la tourne. Cinq formes de son, des coups, des balayages, PCM 16, 24 ou 32 bits jusqu'à 192 kHz. Gardez votre son comme programme, ou exportez-le en WAV.

**Quelle taille, la goutte ?** Chaque goutte tremble à sa propre fréquence. Donnez sa taille, WaveOut calcule la note.

## Est-ce propre ?

<img src="docs/images/fr/verifier.webp" alt="La liste des programmes, la mesure au micro et l'essai à l'oreille">

Le téléphone joue douze notes et s'écoute avec son micro. Faites une mesure quand il est sec : les suivantes y sont comparées, et l'application dit s'il reste quelque chose. Rien n'est enregistré.

## 15 widgets

<img src="docs/images/fr/widgets.webp" alt="Widgets de WaveOut sur l'écran d'accueil">

Eau express, chrono, programmes, haut-parleurs, puissance, durée, fréquence, semaine, conseil, tableau de bord… Plus deux boutons dans les réglages rapides et quatre raccourcis.

## Avec Shizuku, si vous voulez

Tout marche sans. Avec [Shizuku](https://shizuku.rikka.app), WaveOut peut en plus vibrer même quand les vibrations sont coupées, activer « Ne pas déranger » pendant la séance, et couper le son mono qui mélange haut et bas. Tout est remis ensuite.

## Est-ce que ça marche ?

Le son aide l'eau à sortir de l'espace devant le haut-parleur. Il ne sèche pas l'intérieur, et aucune étude ne prouve qu'une fréquence soit magique. Nous expliquons [d'où viennent nos réglages](docs/science.md), et ce que nous n'avons pas trouvé.

> [!WARNING]
> Éloignez le téléphone de vos oreilles, des enfants et des animaux. Eau salée, sucrée ou savonneuse, ou téléphone qui chauffe : éteignez-le et montrez-le à un réparateur.

## Installer

1. [Téléchargez l'APK](https://github.com/joynix28/waveout-app/releases/latest) sur votre téléphone.
2. Ouvrez-la, et autorisez l'installation si Android le demande.
3. Vous aviez la 1.0.0 ? Désinstallez-la d'abord : la signature a changé.

## Les autorisations

| | |
|---|---|
| Vibration, son, séance en arrière-plan | Le cœur de l'application |
| Notifications | Le chrono. Facultatif |
| Micro | Seulement pour la mesure. Facultatif |
| Internet | **Jamais demandé. GitHub le vérifie à chaque compilation** |

## Compiler

```bash
git clone https://github.com/joynix28/waveout-app.git && cd waveout-app
./gradlew :app:assembleDebug
```

GitHub compile, essaie et photographie chaque envoi sur des téléphones simulés, d'Android 9 à 16. Kotlin, Jetpack Compose et Material 3 ; les textes sont dans `tools/langues`, les widgets dans `tools/widgets.py`. Une traduction à corriger ? Une ligne suffit.

## Licence

[MIT](LICENSE). Icônes : [Phosphor](https://phosphoricons.com) (MIT).
