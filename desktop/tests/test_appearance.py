import unittest
from tempfile import TemporaryDirectory
from pathlib import Path
from PIL import Image
import appearance

class AppearanceTests(unittest.TestCase):
    def test_preferences_and_photo(self):
        with TemporaryDirectory() as temp:
            root=Path(temp);pref=root/"appearance.json";photo=root/"photo.jpg"
            self.assertEqual(appearance.load(pref),{"wall":"Graphite","icon":"Pearl"})
            appearance.save(pref,{"wall":"Slate","icon":"Rose"})
            self.assertEqual(appearance.load(pref),{"wall":"Slate","icon":"Rose"})
            pref.write_text('{"wall":"invalid","icon":"invalid"}')
            self.assertEqual(appearance.load(pref),{"wall":"Graphite","icon":"Pearl"})
            source=root/"sample.png";Image.new("RGB",(320,200),"red").save(source)
            appearance.import_photo(source,photo)
            self.assertEqual(appearance.wallpaper({"wall":"Custom photo","icon":"Sage"},photo,100,50).size,(100,50))
            self.assertEqual(appearance.wallpaper({"wall":"Slate","icon":"Rose"},photo,100,50).size,(100,50))
if __name__=="__main__":unittest.main()
