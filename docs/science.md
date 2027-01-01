# Ce que l'on sait, et ce que l'on ne sait pas

WaveOut ne promet pas de miracle. Voici d'où viennent ses réglages.

## 1. Le haut-parleur

Un haut-parleur de téléphone est une petite membrane. Les brevets du domaine situent sa résonance principale le plus souvent **entre 500 et 2 000 Hz** ([US 10,397,700](https://patents.google.com/patent/US10397700B2)) ; un exemplaire mesuré résonne vers **838 Hz**, et c'est là que son déplacement passe par un maximum ([US 9,813,812](https://patents.google.com/patent/US9813812B2)).

En dessous, le déplacement varie peu. On lit souvent que 165 Hz est la fréquence où la membrane bouge « le plus » : pour ce genre de haut-parleur, ce n'est pas ce que montrent ces mesures. Comme la vitesse de l'air suit le déplacement *et* la fréquence, c'est autour de la résonance que l'air remue le plus. Nos programmes y passent donc toujours.

Au-delà de sa course, une membrane frotte et peut s'abîmer ([US 11,146,900](https://patents.google.com/patent/US11146900B2)). D'où des pauses, une amplification coupée au départ, et un avertissement quand on la monte.

## 2. La goutte

Une goutte libre oscille à sa propre fréquence (Rayleigh, 1879). Pour le mode le plus simple, l'ovale :

$$f = \frac{1}{2\pi}\sqrt{\frac{8\,\sigma}{\rho R^3}}$$

avec σ = 0,0728 N/m et ρ = 998 kg/m³ pour de l'eau à 20 °C.

| Diamètre | Fréquence |
|---|---|
| 4 mm | 43 Hz |
| 2 mm | 122 Hz |
| 1,6 mm | 170 Hz |
| 1 mm | 344 Hz |
| 0,6 mm | 740 Hz |

165 Hz convient donc à une goutte d'environ 1,6 mm. Pour les autres, il faut **balayer**. Sur une grille, la goutte est accrochée et la valeur se décale : une étude sur des gouttes posées sur une grille hydrophobe, excitées par le son, a mesuré une forte réponse vers **105 Hz** ([Scientific Reports, 2022](https://doaj.org/article/e176ddb1839746dc9ef023ba50c670d8)). C'est un ordre de grandeur, pas un réglage au hertz près.

## 3. Ce que nous n'avons pas trouvé

- Aucune étude qui prouve que 165 Hz est la meilleure valeur. Elle est partout, sans mesure à l'appui.
- Aucune mesure publiée qui compare des programmes de nettoyage sur de vrais téléphones.
- Pour la poussière, rien de solide : ces programmes reposent sur le bon sens (secousses, balayages), et une brosse souple reste utile.

## 4. Les limites

Le son ne vide que l'espace devant la membrane. Il ne sèche rien et ne répare pas la corrosion. Les fabricants conseillent surtout d'essuyer, de tapoter et de laisser sécher, sans chaleur ni air comprimé ([Samsung](https://www.samsung.com/uk/support/mobile-devices/protect-galaxy-device-after-water-exposure/)).

Vous avez mesuré quelque chose ? [Dites-le nous](https://github.com/joynix28/waveout-app/issues).
