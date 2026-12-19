import unittest
from pathlib import Path
from tempfile import TemporaryDirectory
from core import assistant_name, command, parse_desktop_file
from vault import encrypt, decrypt, atomic_save
from cryptography.exceptions import InvalidTag

class CoreTests(unittest.TestCase):
    def test_assistant_names(self):
        self.assertEqual(assistant_name("Windows"), "NOVA")
        self.assertEqual(assistant_name("Linux"), "KAI")
        self.assertEqual(command(assistant_name()), ("assistant",""))
        self.assertEqual(command("Hey "+assistant_name()+", focus 25"), ("focus","25"))
    def test_commands(self):
        self.assertEqual(command("focus 25"), ("focus","25"))
        self.assertEqual(command("open Firefox"), ("open","Firefox"))
        self.assertEqual(command("mode STUDY"), ("mode","study"))
        for text in ("focus 0", "focus 181", "open", "rm -rf /","curl example.com"):
            self.assertEqual(command(text),("unknown",""))
    def test_desktop_parser(self):
        with TemporaryDirectory() as d:
            path=Path(d)/"example.desktop"
            path.write_text("[Desktop Entry]\nType=Application\nName=Editor\nExec=editor %F\n")
            self.assertEqual(parse_desktop_file(path).name,"Editor")
            path.write_text("[Desktop Entry]\nType=Application\nName=Editor\nExec=editor\nNoDisplay=true\n")
            self.assertIsNone(parse_desktop_file(path))
    def test_vault(self):
        password="sample long password"
        a=encrypt("notes",password)
        self.assertEqual(decrypt(a,password),"notes")
        self.assertNotEqual(a,encrypt("notes",password))
        with self.assertRaises(InvalidTag):decrypt(a,"another long password")
        with self.assertRaises(InvalidTag):decrypt(a[:-1]+bytes([a[-1]^1]),password)
        with TemporaryDirectory() as d:
            path=Path(d)/"vault";atomic_save(path,a);self.assertEqual(path.read_bytes(),a)

if __name__=="__main__":unittest.main()
