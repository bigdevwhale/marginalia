"""Generates art for «Хождение по мукам» (Marginalia) with the Codex CLI image tool.

Codex saves images into ~/.codex/generated_images/<session>/; the newest image of the session named
in the run's output is copied to art/sheets/<id>.png. Sheets that already exist are skipped.

    python tools/gen_art.py                  # everything missing
    python tools/gen_art.py hero st_h0       # only these

The look: a page from a 13th–14th century illuminated manuscript, the art the «Страдающее
средневековье» memes use: flat gold-leaf grounds, lapis and vermilion, deadpan elongated faces,
awkward perspective, worn parchment. No text is ever drawn.
"""
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "art" / "sheets"
GEN = Path.home() / ".codex" / "generated_images"

MS = (
    "Style: an authentic-looking miniature from a 13th-14th century illuminated manuscript (Gothic, Western European): "
    "flat gold-leaf or diapered ground, mineral pigments (lapis blue, vermilion, verdigris green, ochre, lead white) slightly faded and rubbed, "
    "brown-black outlines, naive flat figures with elongated bodies, deadpan melancholic faces with small eyes and sad mouths, "
    "stiff gestures, wrong perspective, a little craquelure and worn parchment. Deadpan and quietly absurd, never gory, nothing frightening. "
    "Muted, not saturated; one clear subject, a quiet background, not every surface decorated. "
    "Every person has exactly two arms and two hands. Original composition, not a copy of a real painting. "
    "Absolutely NO text, NO letters, NO numbers, NO captions, NO speech bubbles anywhere."
)
OBJ = MS + " These are plain objects: NO faces, NO eyes on them."
BG = ("on a flat solid pure magenta (#FF00FF) background. Nothing touches the cell borders. "
      "No grid lines, no frames, no shadows on the background.")
HEAD = "Use your image generation tool to create ONE image. Do nothing else (no file copying).\n\n"
GAME = "for a walking game where a runaway sinner escapes hell (down past Lucifer), climbs the mountain of purgatory and rises through the heavens, like Dante's journey"
HERO = ("the hero: a thin barefoot medieval sinner, young-middle-aged man with short messy brown hair and a short beard, "
        "a long deadpan sad face, plain grey knee-length penitent's tunic with a rope belt, a small bundle at the belt")


HEROINE = ("the heroine: a thin barefoot medieval sinner, young-middle-aged woman with brown hair in a short loose braid under a plain grey kerchief, "
           "a long deadpan sad face, plain grey ankle-length penitent's tunic with a rope belt, a small bundle at the belt")


def sheet(cols, rows, what, things, style=MS, extra=""):
    lst = "\n".join(f"{i + 1}) {t}" for i, t in enumerate(things))
    return (HEAD + f"Image: a sprite sheet of {what} {GAME}.\n" + style + "\n"
            + f"Layout: {cols} columns x {rows} rows of equal square cells {BG} One subject per cell, centered, full figure, with clear margin.\n"
            + extra + f"Subjects in order (left to right, top to bottom):\n{lst}")


def scene(what):
    return (HEAD + f"Image (landscape 3:2): a framed manuscript miniature {GAME}. " + what + "\n" + MS
            + " A thin painted frame of red and blue bands around the picture, a narrow worn parchment margin outside it. "
              "No hero figure in the foreground: this is the place itself, with its own inhabitants small and busy in it.")


# The stages in path order; ids match domain/Path.kt.
STAGES = {
    "h0": "The vestibule of hell on the bank of the dark river Acheron: a grey crowd of souls runs after a blank white banner, a demon clerk sits at a desk with a huge ledger, the ferryman's boat waits at the shore; far up, a tall gate in a rock wall. Gold ground sky.",
    "h1": "Limbo: a calm green meadow with a small castle of seven walls; dignified ancient philosophers in robes argue quietly and hold scrolls; dim gold sky. Peaceful, slightly bored.",
    "h2": "The circle of the whirlwind: a dark blue sky where a great spiral wind carries tiny souls, hats and letters round and round over a rocky ledge.",
    "h3": "The circle of gluttons: cold slanting rain over mud, souls lying in puddles, a big three-headed dog sitting by a cauldron, more sulky than scary.",
    "h4": "The circle of misers and spendthrifts: two crowds push huge heavy sacks towards each other in a ring, bumping and turning back, a fat golden-ochre demon watches. Gold ground.",
    "h5": "The marsh of the river Styx: murky green water, angry souls splashing and wrestling in the mud, a small boat with a lantern at the far side, reeds, a grey sky.",
    "h6": "The city of Dis: red-hot iron walls and towers, small winged figures on the battlements, inside it rows of open stone tombs with little flames, souls sitting up in them and arguing.",
    "h7": "The circle of violence: a river of boiling red-brown water, centaurs with bows walking along the bank, a grey thorny wood behind, hot sand with a slow rain of sparks in the distance.",
    "h8": "The Malebolge: concentric stone ditches crossed by little stone bridges, small black-winged demons with forks running about with papers and stamps, clerical chaos.",
    "h9": "The frozen lake Cocytus: a flat pale-blue sheet of ice under a dark sky, souls frozen up to the chest looking bored, huge giants standing waist-deep in a rocky well at the rim.",
    "h10": "The bottom of hell: an enormous sad winged giant frozen to the waist in ice, so big that only his shaggy fur and side fill the picture, a tiny rope of fur like a ladder; at the bottom a narrow tunnel with a stream leading away into darkness and one star.",
    "a1": "The shore of purgatory at dawn: calm sea, a pale sky with a few last stars and a rosy dawn, reeds at the water, a stern old man with a long white beard standing on the sand, a small boat with an angel at the oars far out.",
    "a2": "The foot of the mountain of purgatory: lazy souls lying in the shade of a boulder, a flowery valley, and up a cliff three steps (white, dark, red) leading to a gate where an angel with a sword sits.",
    "p1": "The first terrace of purgatory: a narrow ledge around the mountain, penitents bent under big stones walk slowly, white marble reliefs carved in the cliff wall. Blue sky.",
    "p2": "The second terrace of purgatory: plain grey-blue rock, penitents sit in a row against the cliff wearing cloth blindfolds, leaning shoulder to shoulder, in coarse grey cloaks.",
    "p3": "The third terrace of purgatory: a thick dark smoke cloud along the ledge, souls walking inside it with their hands out, an angel's light shining through.",
    "p4": "The fourth terrace of purgatory: a crowd of souls running along the ledge at night under the moon, robes flapping, one stops to catch breath.",
    "p5": "The fifth terrace of purgatory: souls lying face down on the ledge with hands behind their backs, a calm earthquake-shaken mountain, a ray of light.",
    "p6": "The sixth terrace of purgatory: thin hungry souls stand around a strange tree with fragrant fruit and a spring of water falling over its leaves.",
    "p7": "The seventh terrace of purgatory: a wall of flames along the edge of the ledge, souls walk calmly inside the fire singing, an angel stands beyond it.",
    "p8": "The earthly paradise on top of the mountain: a fresh green forest with flowers, a clear river with two streams, birds in the branches, golden morning light.",
    "s1": "The heaven of the Moon: a pale pearl-silver sphere like a cloud of mother-of-pearl, faint gentle faces of souls appear in it like reflections in water, a few stars.",
    "s2": "The heaven of Mercury: a bright small sphere full of glowing souls rushing towards a visitor in thousands of little lights, a slightly showy fanfare feeling.",
    "s3": "The heaven of Venus: a warm rose-gold sphere where small lights spin in a round dance, musicians with harps and viols, soft and tender.",
    "s4": "The heaven of the Sun: brilliant gold, twelve wise men in robes holding hands in a circle around a centre of light, books at their feet.",
    "s5": "The heaven of Mars: a deep red sphere with a huge cross made of tiny glowing knights' souls, banners, calm and solemn.",
    "s6": "The heaven of Jupiter: silver-white sphere, little glowing souls arranged in the shape of a great eagle in the sky, scales of justice below.",
    "s7": "The heaven of Saturn: crystalline silence, a tall golden ladder going up beyond the top of the picture, a few hooded monks sitting still.",
    "s8": "The heaven of the fixed stars: deep lapis night full of gold stars, and far below a tiny green-brown earth like a pea; a garden of lights.",
    "s9": "The Primum Mobile: a single tiny point of intense light in the centre surrounded by nine concentric rings of small winged angels, gold on lapis.",
    "s10": "The Empyrean: an immense white rose of many tiers seen from the front, filled with tiny white-robed souls, golden light pouring down, a few angels like bees flying between the petals.",
}

# Drolleries: the first 31 are found at the end of each stage (same order as STAGES), the rest by walking conditions.
DROLLERIES = [
    "a frog in a hooded cloak rowing a tiny boat with one oar",
    "an owl in a scholar's cap reading a scroll upside down",
    "a hare chasing its own hat blown away by the wind",
    "a small three-headed dog carrying three bones, one in each mouth",
    "a snail dragging a heavy money sack",
    "a heron standing in a little boat holding an oar",
    "a salamander warming its paws at an oil lamp",
    "a hare-centaur (hare body with a little man's torso) with a bow",
    "a monkey scribe with a quill and a big stamp",
    "a bearded fish skating on ice",
    "a bat hanging upside down reading a book",
    "a crane washing its face with dew from a reed",
    "a knight in chainmail kneeling before a giant snail, sword dropped",
    "a donkey proudly carrying a large stone on its back",
    "a cat with a cloth blindfold playing a lute",
    "a fox swinging a censer with a puff of smoke",
    "a rabbit running with a small banner",
    "a tiny dragon lying flat on a single gold coin",
    "a pig sadly looking at an apple on a plate",
    "a small bird calmly stepping through little flames",
    "a unicorn drinking from a stream",
    "a hare grinding in a mortar under a crescent moon",
    "a peacock carrying a rolled message",
    "a bear playing a harp",
    "a small lion with a golden sunburst mane",
    "a white rabbit in armour with a lance",
    "an eagle holding scales in its talons",
    "a monk climbing a golden ladder",
    "a hedgehog carrying a golden star on its back",
    "a lion cub with small wings turning a wheel",
    "a little bird sitting on a white rose holding a golden twig",
    # by conditions
    "a man riding a goat backwards holding a jug",
    "a white rabbit with a battle axe chasing a frightened man",
    "a snail with a tiny castle on its back instead of a shell",
    "a hybrid creature with a bishop's head on a dog's body and a long curly tail",
    "a fox in a monk's habit preaching to three geese",
    "a cat holding a rat like a baby, solemn",
    "a monkey playing bagpipes",
    "a snail in armour riding a horse",
    "a rooster blowing a long straight trumpet",
    "an owl carrying a lantern",
    "a wolf in a monk's hood howling",
    "a hedgehog holding a candle",
    "a donkey reading a book wearing spectacles",
    "a black cat walking under a ladder",
    "a bear dancing with a tambourine",
    "a boar carrying a holly wreath",
    "a stag with fresh green leaves sprouting from its antlers",
    "a little man with a small tree growing out of his hat",
    "a snail with a walking staff and a bundle on its back",
    "a dog in a pilgrim's hat with a scallop shell",
    "a heron wearing tall boots",
    "a turtle carrying a bell tower on its shell",
    "a pig holding a sealed parchment scroll",
    "a crow taking a twig from a frog",
    "a sad bestiary lion with a human-like face holding a bare twig in its mouth",
    "a griffin carrying a pilgrim's bundle on a stick",
    "a goat walking home with a bundle on a stick over its shoulder",
    "a small red devil counting on its fingers, puzzled",
    "seven small birds sitting in a row on a branch",
]

GUARDIANS = [
    "Charon: an old grey-bearded ferryman with a long pole standing in a small boat",
    "Minos: a crowned judge on a throne with a long serpent-like tail wrapped around his body",
    "a pot-bellied demon blowing a pair of large bellows",
    "Cerberus: a big shaggy three-headed dog, sulky and wet",
    "Plutus: a fat ochre demon clutching a money bag, mouth open mid-mumble",
    "Phlegyas: an angry boatman with an oar standing in a small boat",
    "three Furies: three grim women with snake hair sitting on a stretch of wall",
    "Nessus: a centaur with a bow and a quiver",
    "three small black winged demons with forks, arguing, one holding papers",
    "Antaeus: a huge bearded giant shown from the waist up, holding out an open palm",
    "a demon clerk with spectacles writing in a huge ledger at a desk",
    "a little demon peddler with a tray of sealed scrolls hanging from his neck",
    "Cato: a stern old man with a long white beard and a staff",
    "a gate angel with red wings and a sword, seated on a step",
    "a terrace angel in white with blue wings holding a soft feather",
    "Lucifer: an enormous sad three-faced winged giant frozen to the waist in ice, bored, not scary",
]

JOBS = {k: scene(v) for k, v in ((f"st_{k}", v) for k, v in STAGES.items())}
JOBS.update({
    "hero": sheet(4, 2, f"8 poses of the same character, {HERO}", [
        "walking to the right",
        "walking to the right with a pickaxe over his shoulder",
        "exhausted, leaning forward, hands on knees",
        "looking with disbelief at a single bare twig in his hand",
        "climbing up, seen from the back, reaching up",
        "kneeling with hands together, eyes rolled up",
        "asleep curled up on the ground",
        "rejoicing with both arms raised",
    ]),
    "heroine": sheet(4, 2, f"8 poses of the same character, {HEROINE}", [
        "walking to the right",
        "walking to the right with a pickaxe over her shoulder",
        "exhausted, leaning forward, hands on knees",
        "looking with disbelief at a single bare twig in her hand",
        "climbing up, seen from the back, reaching up",
        "kneeling with hands together, eyes rolled up",
        "asleep curled up on the ground",
        "rejoicing with both arms raised",
    ]),
    "wantedf": sheet(2, 2, f"4 head-and-shoulders portraits of the same woman, {HEROINE}, as drawn on four 'wanted' posters by four artists of growing skill", [
        "a crude wrong drawing: horns, wild snake-like hair, crossed eyes, barely resembling her",
        "still wrong: a big nose and a fancy hat she never wore, but the sad face is starting to show",
        "almost right: her long sad face and kerchief, slightly too grim",
        "a perfectly accurate, careful portrait of her, deadpan and sad",
    ], extra="Each portrait sits on its own small rectangle of rough parchment with torn edges. "),
    "guardians1": sheet(4, 2, "8 guardians of hell", GUARDIANS[:8]),
    "guardians2": sheet(4, 2, "8 guardians of hell and purgatory", GUARDIANS[8:]),
    "wanted": sheet(2, 2, f"4 head-and-shoulders portraits of the same man, {HERO}, as drawn on four 'wanted' posters by four artists of growing skill", [
        "a crude wrong drawing: horns, a beard to the waist, crossed eyes, barely resembling him",
        "still wrong: a big nose and a hat he never wore, but the sad face is starting to show",
        "almost right: his long sad face and short beard, slightly too grim",
        "a perfectly accurate, careful portrait of him, deadpan and sad",
    ], extra="Each portrait sits on its own small rectangle of rough parchment with torn edges. "),
    "items": sheet(4, 2, "8 objects", [
        "a single bare dry twig",
        "a twig with one fresh green leaf",
        "a golden twig shining",
        "a sealed parchment indulgence with a red wax seal and ribbon",
        "a thick bound case file tied with string",
        "a round red wax seal",
        "a simple pickaxe",
        "a quill pen and an ink pot",
    ], OBJ),
    "page": HEAD + "Image (portrait 9:16): an empty page of an old manuscript, worn warm parchment with faint stains, ruled margins, "
            "a delicate border of thin painted vines with tiny leaves only in the outer margins, the whole centre plain and empty. "
            "Muted, authentic, no text, no letters, no figures.",
    "icon": HEAD + "Image (square): an app icon: a single bare dry twig lying across a round medallion of flat gold leaf, "
            "framed by a thin vermilion and lapis ring, on a deep lapis-blue square; medieval manuscript illumination style, "
            "flat, bold, readable small. No text.",
})
ICON = (HEAD + "Image (square, 1:1): a launcher app icon {}. Medieval manuscript illumination style (13th-14th c.), "
        "flat colours, bold dark ink outlines, readable at a tiny size, one subject only, no small details, no text, no letters. "
        "The background is ONE flat solid colour filling the whole square edge to edge (no frame, no border, no vignette, no rounded corners). "
        "The subject is centred and fits inside the central 60% of the square, with generous empty background around it.")
JOBS.update({
    "icon_a": ICON.format("of the runaway: " + HERO + ", running to the right in mid-stride, clutching one bare twig, a sad deadpan face; "
                          "on a flat gold-ochre background"),
    "icon_b": ICON.format("of a funny medieval manuscript lion (as drawn by monks who never saw a lion: human-like sad face, curly mane), "
                          "sitting and holding out one bare dry twig in its paw as if paying wages; on a flat deep lapis-blue background"),
    "icon_c": ICON.format("of a small red demon's clawed hand from the top dropping one bare dry twig into an open human palm from below, "
                          "the payment of wages; on a flat gold-ochre background"),
    "icon_d": ICON.format("of a tiny barefoot sinner in a grey tunic running down a winding stair into a dark round pit with small red flames, "
                          "seen from above, one twig in his hand; on a flat parchment-cream background"),
})
for n in range(8):
    part = DROLLERIES[n * 8:(n + 1) * 8]
    JOBS[f"dr{n + 1}"] = sheet(4, (len(part) + 3) // 4, f"{len(part)} marginal drolleries (the odd little creatures drawn in manuscript margins)", part)


def image_of(output):
    m = re.search(r"session id:\s*([0-9a-f-]+)", output)
    if not m:
        return None
    pngs = sorted((GEN / m.group(1)).glob("*.png"), key=lambda p: p.stat().st_mtime)
    return pngs[-1] if pngs else None


def run(job):
    name, prompt = job
    dst = OUT / f"{name}.png"
    if dst.exists():
        return f"{name}: exists"
    r = subprocess.run([shutil.which("codex.cmd") or "codex", "exec", "--skip-git-repo-check", "--sandbox", "read-only", "-"],
                       input=prompt, text=True, encoding="utf-8", errors="replace", capture_output=True, cwd=str(ROOT))
    p = image_of((r.stdout or "") + (r.stderr or ""))
    if p is None:
        return f"{name}: FAILED\n{(r.stdout or '')[-600:]}{(r.stderr or '')[-600:]}"
    shutil.copy(p, dst)
    return f"{name}: ok"


if __name__ == "__main__":
    OUT.mkdir(parents=True, exist_ok=True)
    names = sys.argv[1:] or list(JOBS)
    with ThreadPoolExecutor(6) as ex:
        for line in ex.map(run, [(n, JOBS[n]) for n in names]):
            print(line, flush=True)
