# 0015: Real dish photos from Wikimedia Commons, with credits

**Status:** accepted

**Context:** Illustrated placeholders looked childish. We need real photographs that are free to use.

**Decision:** Use photos from Wikimedia Commons under CC0, public domain, CC BY or CC BY-SA licences. Photos were chosen by a script (search, licence filter, size and shape filter) and then reviewed by eye on a contact sheet; weak matches were replaced or left as placeholders. Each photo is cropped to 4:3, resized to 640x480 and stored in the project (not hot-linked). Credits are listed on the site at `/credits` and in `docs/PHOTO_CREDITS.md`.

**Why:** hot-linking is slow, unreliable and rude to the host; stored files load fast and survive. CC BY / CC BY-SA require attribution, hence the credits page. All photographer names, licences and source links come from the Commons metadata.

**Limits:** three dishes (garlic bread, mushroom risotto, sparkling water) have no photo yet and use placeholder art. Commons photos are amateur-quality in places and do not follow one visual style. Wikimedia's API throttles automated searches; the script retries politely. CC BY-SA asks that adaptations (our crops) are shared under the same licence: acceptable for a portfolio project, to be reviewed before any commercial use.
