# Gender marks in the story texts

The runaway can be a man (беглец) or a woman (беглянка); the player chooses. Every text in
`app/src/main/assets/story/*.json` is written for a man and must get marks wherever the hero's gender shows.

## Syntax

`{male|female}` – the app shows the left part for a man, the right for a woman. Both parts may be empty
(`{|а}` is allowed but write whole words where it reads clearer: `{прошёл|прошла}`). No nesting, no `|` or
`{}` inside a part. `{sin}` (no `|`) is a different placeholder: leave it exactly as it is.

## What to mark (RU field)

- the hero's nouns: `{Беглец|Беглянка}`, `{беглеца|беглянку}`, `{беглецу|беглянке}`, `{беглецом|беглянкой}`,
  `{беглеце|беглянке}`; «грешник/грешница», «новенький/новенькая», «работник/работница» etc. when it is him;
- pronouns for the hero: `{он|она}`, `{его|её}`, `{ему|ей}`, `{им|ей}`, `{нём|ней}`, `{него|неё}`, `{нему|ней}`, `{ним|ней}`;
  possessive «его» → `{его|её}`;
- past-tense verbs, short adjectives and participles agreeing with the hero:
  `{прошёл|прошла}`, `{сказал|сказала}`, `{устал|устала}`, `{рад|рада}`, `{должен|должна}`, `{сам|сама}`, `{один|одна}`;
- speech of others about or to the hero: «молодой человек» → `{молодой человек|девушка}`, «мужик» → `{мужик|баба}`,
  «брат» → `{брат|сестра}`, «парень» → `{парень|девка}` (choose what fits the joke and register).
- the hero's own first-person lines: «я пришёл» → `я {пришёл|пришла}`.

Do NOT mark words about other characters (guardians, demons, Charon, angels, crowds). «Он» that refers to a
guardian stays. Read every sentence and decide who it is about. Don't change anything else in the text:
no rewording, no style fixes, keep punctuation, «–» dashes and quotes as they are.

If an agreement can't be expressed with a simple swap (the joke depends on him being a man, e.g. a beard),
rewrite minimally so both versions work, e.g. `{борода|коса}`, and list such places in your report.

## What to mark (EN field)

`{he|she}`, `{him|her}`, `{his|her}`, `{himself|herself}`, `{man|woman}`, `{sir|madam}`, `{lad|lass}`, `{brother|sister}`
and the like, only when it's the hero. «his» before a noun → `{his|her}`; standalone «his» → `{his|hers}`.

## Sentence case

Keep the capital: sentence-initial `{Он|Она}`, `{He|She}`.

## Check

After editing, the file must still be valid JSON (run `python -c "import json,sys;json.load(open(sys.argv[1],encoding='utf-8'))" FILE`),
every `{` must close, every mark must have exactly one `|`, and `{sin}` must be untouched. Write UTF-8 without BOM.
A quick self-check script: render each text twice (left parts / right parts) with
`re.sub(r'\{([^{}|]*)\|([^{}|]*)\}', r'\1', t)` / `r'\2'` and read a sample of the female version for agreement.
