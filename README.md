# SuperAbilities (first build, not yet compiled or tested)

For Paper 1.21.4 or newer 1.21.x, with Java 21.

## Build the jar
**With GitHub (nothing to install):** create a repository, upload everything in this folder
(including the hidden `.github` folder), open the Actions tab, wait for "Build plugin",
then download the `SuperAbilities` artifact.

**On your computer:** install JDK 21 and Maven, then run `mvn package`. The jar is in `target/`.

Put the jar in your server's `plugins` folder and restart.
If the build fails, send Claude the error text.

## Playing
- New players get a random ability.
- `/abilities` opens your menu.
- `F` uses the selected power, `Sneak + F` switches. `/ability 1`, `2`, `3` also work.
- Kills unlock powers. Dying to a player takes one away. At -3 you are banned.

## Admin (ops)
- `/abilities admin` take any ability (testing)
- `/abilities set <player> <ability>`
- `/abilities score <player> <number>` (use this to unlock powers while testing)
- `/abilities revive <player>`
- `/abilities reload`

Kill requirements and cooldowns are in `plugins/SuperAbilities/config.yml`.

## Choices made where the design doc didn't say
- Medusa, Werewolf and Atlas unlock at 2, 8 and 15 kills.
- Werewolf Howl has a 60s cooldown. Atlas' Titan's Wrath has 120s.
- Only deaths to players cost score (`lose-score-on-any-death` changes that).
- Powers never break blocks. Players on the same `/team` are not hit.
- Artemis' draw-speed buff is faster arrows instead.
- Anubis' secret: 20 kills while standing on sand (or in Sand Cloud). Changing form has a 5 minute cooldown.
- Cooldowns reset when the server restarts.

## Not built yet
Bosses and arenas, amulets and boss drops, Thor and Loki, Echobreaker and other crafting,
the ability trader, the revive altar, and the 15-minute "defend it" coordinate leak.
