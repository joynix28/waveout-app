# WaveOut

- Compiler : `./gradlew :app:assembleRelease`. Essais : `./gradlew :app:testDebugUnitTest`. Langues : `python3 tools/langues.py verifier`.
- Jamais d'autorisation INTERNET : la compilation s'arrête si elle apparaît.
- Textes : `tools/langues/*.txt`, toujours dans les sept langues, puis `python3 tools/langues.py`. Ne pas modifier les `strings.xml` à la main.
- Widgets : `tools/widgets.py` écrit dessins, fiches et manifeste ; le contenu est dans `widget/Widgets.kt`.
- `sound/Model.kt`, `Synth.kt` et `Wav.kt` n'utilisent rien d'Android : tout réglage de son se vérifie dans `SoundTest`.
- Ce que l'on change sur le téléphone (volume, mono, ne pas déranger) est noté avant, et remis même après un arrêt brutal.
- Le verre (`ui/Glass.kt`) est réservé à ce qui flotte, jamais au contenu. Cibles de 48 dp, contraste 4,5:1, texte à 200 %.
- Publier : changer `versionName` et `versionCode`, décrire dans `CHANGELOG.md`, pousser sur `main`.
