# Local MII FHIR validator: changes for MTB_Formular

The FHIR export of this app (`GET /mtb-diagnoses/{pk}/fhir.xml`) and its "Validate FHIR (MII)" button are
checked against a local instance of the MII FHIR validator,
https://github.com/medizininformatik-initiative/mii-fhir-validator (see decisions 0012 and 0013 in
`docs/decisions/`). This folder records what was changed in that validator so that it can be set up again
the same way.

| Service | URL on this host | Container |
|---|---|---|
| Validator (`POST /validateResource`, `GET /health`) | http://localhost:8083 | `fhir-validator` |
| Blaze terminology server | http://localhost:8082/fhir | `blaze-terminology` |

Setup used (2026-12-17): validator image `ghcr.io/medizininformatik-initiative/mii-fhir-validator:0.0.1-alpha.10`,
Docker Compose profile `blaze`, checkout in `~/mii-fhir-validator/mii-fhir-validator`.

## 1. Terminology loaded into Blaze

The validator checks codes against Blaze. The MII terminology (ICD-10-GM 2009-2026, ICD-O-3 2003/2014/2019 and
the MII CodeSystems, about 120 CodeSystems) was loaded into Blaze by the owner, following the validator's own
README. Check it:

```bash
curl -s "http://localhost:8082/fhir/CodeSystem?url=http://fhir.de/CodeSystem/bfarm/icd-10-gm&_elements=version&_count=50"
```

ICD-10-GM `2026` must be in the result.

## 2. Problem: ICD-10-GM 2026 codes fail the MII ValueSet

Every diagnosis coded with ICD-10-GM 2026 got this error, although the code is valid:

```
The code provided (http://fhir.de/CodeSystem/bfarm/icd-10-gm#C50.4) was not found in the value set
'MII VS Diagnose ICD-10-GM' (.../ValueSet/mii-vs-diagnose-icd10gm|2026.0.0) ... A definition for the code
system `http://fhir.de/CodeSystem/bfarm/icd-10-gm|2026` could not be found, so the code cannot be validated.
```

Cause (clearing the validator's terminology cache did **not** help):

- The ValueSet `mii-vs-diagnose-icd10gm` in `kerndatensatz.base#2026.0.0` includes ICD-10-GM **2009-2025** only.
  `kerndatensatz.base#2026.0.1` (and 2027.0.0) add **2026**.
- The validator's `IG_PARAMS` already lists `base#2026.0.1`, but `kerndatensatz.mtb#2026.0.1` declares in its
  `package/package.json` a dependency on `base` **2026.0.0** and on `patho` **2026.0.0** (which itself depends on
  `base` 2026.0.0). So `base#2026.0.0` is loaded too, and its ValueSet is the one used for the MTB profile's
  unversioned binding.
- Blaze confirms the code itself: `CodeSystem/$validate-code` for `C50.4` in ICD-10-GM 2026
  answers valid.

## 3. Fix: a locally patched MTB package

The MTB package is rebuilt with two dependency lines changed in `package/package.json`; nothing else changes
(same 308 files):

```diff
-    "de.medizininformatikinitiative.kerndatensatz.base": "2026.0.0",
+    "de.medizininformatikinitiative.kerndatensatz.base": "2026.0.1",
-    "de.medizininformatikinitiative.kerndatensatz.patho": "2026.0.0",
+    "de.medizininformatikinitiative.kerndatensatz.patho": "2026.0.2",
```

`patho#2026.0.2` depends on `base` `2026.0.x` and is the version the validator image ships. The other MTB
dependencies (molgen 2026.0.4, onkologie 2026.0.3, biobank, consent, medikation, meta, studie) do not pin
`base#2026.0.0`.

### Steps

1. Build the patched package and install it into the validator checkout:

   ```bash
   fhir-validator/patch-mtb-package.sh --install ~/mii-fhir-validator/mii-fhir-validator
   ```

   The script downloads `mtb#2026.0.1` from https://packages.simplifier.net, checks its SHA-256
   (`f3297cbd…f526`), changes the two lines (and stops if they are not as expected), writes
   `de.medizininformatikinitiative.kerndatensatz.mtb-2026.0.1-base2026.0.1.tgz` (deterministic, SHA-256
   `340e911a4161ea1e5128e237d50a331ca07b2f3a8c8f93d3be1849c201cf68a6`) and with `--install`:
   - copies it to `<checkout>/igs/` (mounted read-only into the container as `/igs`),
   - backs up `<checkout>/.env` to `.env.bak-<timestamp>`,
   - replaces `-ig de.medizininformatikinitiative.kerndatensatz.mtb#2026.0.1` in the `IG_PARAMS=` line by
     `-ig /igs/de.medizininformatikinitiative.kerndatensatz.mtb-2026.0.1-base2026.0.1.tgz`.

   Without `--install` it only builds the file (`--out <dir>` chooses where).

   Resulting line in `.env`:

   ```
   IG_PARAMS="-ig de.basisprofil.r4#1.5.4 -ig de.medizininformatikinitiative.kerndatensatz.meta#2026.0.0 -ig de.medizininformatikinitiative.kerndatensatz.base#2026.0.1 -ig de.medizininformatikinitiative.kerndatensatz.onkologie#2026.0.3 -ig de.medizininformatikinitiative.kerndatensatz.molgen#2026.0.4 -ig /igs/de.medizininformatikinitiative.kerndatensatz.mtb-2026.0.1-base2026.0.1.tgz"
   ```

2. Optional: remove `base#2026.0.0` from the validator's package cache (the Docker volume
   `fhir-package-cache`), so it cannot be loaded by accident. Remove only that folder; an empty volume is
   refilled from the image, including `base#2026.0.0`.

   ```bash
   docker volume ls | grep fhir-package-cache          # e.g. mii-fhir-validator_fhir-package-cache
   docker run --rm -v mii-fhir-validator_fhir-package-cache:/p alpine \
     rm -rf '/p/de.medizininformatikinitiative.kerndatensatz.base#2026.0.0'
   ```

   This starts a throw-away container from the tiny `alpine` Linux image (`docker run ... alpine`), mounts the
   volume into it at `/p` (`-v <volume>:/p`), runs the one `rm -rf` command inside it and deletes the container
   when the command ends (`--rm`). It is needed because a named Docker volume lives in Docker's own storage
   (`/var/lib/docker/volumes/...`), which is not directly writable from the host as a normal user.
   Stop the validator first (`docker compose --profile blaze stop validator`) so it does not use the folder
   while it is deleted.

3. Recreate the validator so it reads the new `.env` (a plain `docker restart` keeps the old environment):

   ```bash
   cd ~/mii-fhir-validator/mii-fhir-validator
   docker compose --profile blaze up -d
   docker compose logs -f validator      # wait until the IGs are loaded and /health answers {"status":"UP"}
   ```

4. Check: validate a sample in the app ("Validate FHIR (MII)" on a diagnosis detail page) or post an export:

   ```bash
   curl -X POST http://localhost:8083/validateResource \
     -H "Content-Type: application/fhir+xml" -H "Accept: application/fhir+xml" \
     --data-binary @docs/fhir-examples/MTB-119-fhir-export.xml
   ```

   The ICD-10-GM error from section 2 must be gone.

### Undo

Restore the `.env` backup (or put `-ig de.medizininformatikinitiative.kerndatensatz.mtb#2026.0.1` back into
`IG_PARAMS`), delete the `.tgz` from `igs/` and run `docker compose --profile blaze up -d`.

## 4. Known remaining error (not fixed locally)

`Condition.stage.type` in `mii-pr-mtb-diagnose-primaertumor` is fixed to the NCIt code system URL
`https://nih-ncpi.github.io/ncpi-fhir-ig/CodeSystem-ncit.html`, which no package and no terminology server
defines, so the validator reports "code system ... was not found" for every staging. This has to be fixed in
the MII MTB module (the usual NCIt URL is `http://ncicb.nci.nih.gov/xml/owl/EVS/Thesaurus.owl`).

## 5. When to drop the patch

As soon as MII publishes an MTB package that depends on `base` 2026.0.1 or later, put that package back into
`IG_PARAMS` (`-ig de.medizininformatikinitiative.kerndatensatz.mtb#<version>`), remove the patched `.tgz` and
recreate the container. Until then the local validator differs from the official MII setup in these two
dependency lines.
