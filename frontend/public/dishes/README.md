# Dish photos

Dishes show placeholder art (a gradient + emoji) until they have a real photo.

To add real photos later:
1. Put the image files in this folder (for example `margherita.webp`). Use about 640x480 px, WebP or JPEG, under 100 KB each.
2. Point the dish at it with a new database migration, e.g.
   `UPDATE menu_items SET image_url = '/dishes/margherita.webp' WHERE name = 'Margherita';`
3. Keep a note of each photo's source and licence (credit if required).

No code change is needed: the app uses the photo when `image_url` is set and the file loads.
