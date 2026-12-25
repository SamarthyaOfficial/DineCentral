# Dish photos

Real photographs (640x480 JPEG, about 50-150 KB each), one per dish, named `<dish-slug>.jpg`.
They come from Wikimedia Commons under free licences; the photographers and licences are listed in
`src/data/photoCredits.json` (shown on the site at /credits) and in `docs/PHOTO_CREDITS.md`.

A dish without a photo shows illustrated placeholder art instead. Currently: Garlic Bread,
Mushroom Risotto and Sparkling Water.

To add or replace a photo:
1. Put the JPEG here (about 640x480, under 150 KB). Keep a note of its source and licence.
2. Add a NEW database migration that sets `image_url` (see backend/.../V11__photos_only_where_they_exist.sql).
3. Add the photo to the credits files.
