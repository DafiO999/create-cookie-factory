"""Tests for curseforge_upload.py: the release jar against a stand-in CurseForge. No token or network needed.

Run from the repository root: python3 -m unittest discover -s .github/scripts -p 'test_*.py'
"""
import json
import os
import re
import shutil
import tempfile
import tomllib
import unittest
import zipfile
from email.parser import BytesParser
from email.policy import HTTP
from pathlib import Path

import curseforge_upload as cf

REPO = Path(__file__).resolve().parents[2]
VERSION = "0.2.0"
PROJECT = "1234567"
CHANGELOG = f"# Changelog\n\n## {VERSION}\n\nNew cookies.\n\n### Details\n\n- One.\n\n## 0.1.0\n\n- Older notes.\n"
NOTES = "New cookies.\n\n### Details\n\n- One.\n"
CREATES = "[6.0.0,6.1)"
JAR = f"create-cookie-factory-neoforge-1.21.1-{VERSION}.jar"


def descriptor(create_range=CREATES, version=VERSION, minecraft="[1.21.1]", extra=""):
    return f'''modLoader = "javafml"
loaderVersion = "[1,)"
license = "MIT"

[[mods]]
modId = "create_cookie_factory"
version = "{version}"

[[dependencies.create_cookie_factory]]
modId = "minecraft"
type = "required"
versionRange = "{minecraft}"

[[dependencies.create_cookie_factory]]
modId = "create"
type = "required"
versionRange = "{create_range}"
{extra}'''


def write_jar(path, text, name=cf.DESCRIPTOR):
    with zipfile.ZipFile(path, "w") as archive:
        archive.writestr(name, text)


class FakeCurseForge:
    """Answers like CurseForge's upload API and records every upload."""

    TYPES = [{"id": 6, "slug": "minecraft-1-21"}, {"id": 50, "slug": "bukkit"}, {"id": 68441, "slug": "modloader"},
             {"id": 75208, "slug": "environment"}]

    def __init__(self, missing=()):
        self.uploads = []
        # 1.21.1 also exists under another game version type.
        versions = [("1.21.1", 50), ("1.21.1", 6), ("NeoForge", 68441), ("Client", 75208), ("Server", 75208)]
        self.versions = [{"id": 1000 + index, "gameVersionTypeID": type_id, "name": name}
                         for index, (name, type_id) in enumerate(versions) if name not in missing]

    def call(self, path, data=None, content_type=None):
        if path == "/game/versions":
            return self.versions
        if path == "/game/version-types":
            return self.TYPES
        assert path == f"/projects/{PROJECT}/upload-file", path
        message = BytesParser(policy=HTTP).parsebytes(f"Content-Type: {content_type}\r\n\r\n".encode() + data)
        parts = {part.get_param("name", header="content-disposition"): part for part in message.iter_parts()}
        self.uploads.append({"metadata": json.loads(parts["metadata"].get_content()),
                             "filename": parts["file"].get_filename(),
                             "bytes": parts["file"].get_payload(decode=True)})
        return {"id": 9000 + len(self.uploads)}


class ReleaseTest(unittest.TestCase):
    def setUp(self):
        self.root = Path(tempfile.mkdtemp())
        self.addCleanup(shutil.rmtree, self.root)
        (self.root / "gradle.properties").write_text(f"modVersion={VERSION}\ncreateVersion=6.0.10\n")
        (self.root / "CHANGELOG.md").write_text(CHANGELOG)
        self.write_versions("6.0.10", "6.0.0", "6.0.9")
        self.jars = self.root / "build" / "release"
        self.jars.mkdir(parents=True)
        write_jar(self.jars / JAR, descriptor())
        self.fake = None
        os.environ["CURSEFORGE_TOKEN"] = "test-token"
        self.addCleanup(os.environ.pop, "CURSEFORGE_TOKEN", None)

    def write_versions(self, *versions):
        path = self.root / cf.CREATE_VERSIONS
        path.parent.mkdir(exist_ok=True)
        path.write_text("# Create release=Modrinth version\n" + "".join(f"{v}=1.21.1-{v}\n" for v in versions))

    def run_script(self, *args, **fake_options):
        lines = []

        def connect(token):
            self.assertEqual(token, "test-token")
            self.fake = FakeCurseForge(**fake_options)
            return self.fake

        cf.run(list(args), root=self.root, connect=connect, out=lines.append)
        return "\n".join(lines)

    def assert_fails(self, message, *args, **fake_options):
        with self.assertRaises(cf.ReleaseError) as caught:
            self.run_script(*args, **fake_options)
        self.assertIn(message, str(caught.exception))
        if self.fake:
            self.assertEqual(self.fake.uploads, [], "nothing may be uploaded after a failed check")

    def test_verify_accepts_one_jar_for_every_create_release(self):
        self.assertIn(f"{JAR}: ", self.run_script("--verify"))
        self.assertIsNone(self.fake, "--verify must not contact CurseForge")

    def test_dry_run_shows_the_jar_and_only_this_versions_notes(self):
        output = self.run_script("--tag", f"v{VERSION}", "--dry-run")
        self.assertIn(f'{JAR}: "Create: Cookie Factory {VERSION} (NeoForge 1.21.1)", release, 1.21.1, NeoForge, Client, Server'
                      f", requires create, Create {CREATES}", output)
        self.assertIn(NOTES, output)
        self.assertNotIn("Older notes", output)
        self.assertIsNone(self.fake, "--dry-run must not contact CurseForge")

    def test_check_resolves_every_tag_and_uploads_nothing(self):
        output = self.run_script("--tag", f"v{VERSION}", "--check", "--notes-out", str(self.root / "notes.md"))
        self.assertIn("All CurseForge tags found.", output)
        self.assertEqual(self.fake.uploads, [])
        self.assertEqual((self.root / "notes.md").read_text(), NOTES)

    def test_upload_publishes_the_jar_once(self):
        self.run_script("--tag", f"v{VERSION}", "--project", PROJECT)
        self.assertEqual(self.fake.uploads, [{"filename": JAR, "bytes": (self.jars / JAR).read_bytes(), "metadata": {
            "changelog": NOTES, "changelogType": "markdown", "releaseType": "release",
            "displayName": f"Create: Cookie Factory {VERSION} (NeoForge 1.21.1)",
            "gameVersions": [1001, 1002, 1003, 1004],
            "relations": {"projects": [{"slug": "create", "type": "requiredDependency"}]}}}])

    def test_missing_jar(self):
        (self.jars / JAR).unlink()
        self.assert_fails(f"Missing {JAR}", "--tag", f"v{VERSION}", "--project", PROJECT)

    def test_unexpected_jar(self):
        write_jar(self.jars / JAR.replace(VERSION, "0.1.0"), descriptor(version="0.1.0"))
        self.assert_fails(f"Unexpected {JAR.replace(VERSION, '0.1.0')}", "--verify")

    def test_damaged_jar(self):
        (self.jars / JAR).write_bytes(b"not a zip")
        self.assert_fails("not a valid jar", "--verify")

    def test_jar_that_declares_something_else(self):
        wrong = {
            f"declares create [6.0.9,6.1), not {CREATES}": descriptor("[6.0.9,6.1)"),
            "declares minecraft [1.21.4], not [1.21.1]": descriptor(minecraft="[1.21.4]"),
            f"mod version is 0.1.0, not {VERSION}": descriptor(version="0.1.0"),
            "requires jei, which has no CurseForge project": descriptor(
                extra='\n[[dependencies.create_cookie_factory]]\nmodId = "jei"\ntype = "required"\n'),
        }
        for message, text in wrong.items():
            with self.subTest(message):
                write_jar(self.jars / JAR, text)
                self.assert_fails(message, "--verify")

    def test_jar_for_another_loader(self):
        write_jar(self.jars / JAR, "{}", "fabric.mod.json")
        self.assert_fails("expected only META-INF/neoforge.mods.toml for NeoForge, found fabric.mod.json", "--verify")

    def test_create_release_outside_6_0(self):
        self.write_versions("6.0.10", "6.1.0")
        self.assert_fails("6.1.0 is not a Create 6.0 release", "--verify")

    def test_tag_that_is_not_mod_version(self):
        self.assert_fails(f"Tag v0.3.0 does not match modVersion {VERSION}", "--tag", "v0.3.0", "--project", PROJECT)

    def test_changelog_heading_must_name_the_exact_version(self):
        (self.root / "CHANGELOG.md").write_text(f"## {VERSION}.1\n\n- Other notes.\n")
        self.assert_fails(f"CHANGELOG.md has no section '## {VERSION}'", "--tag", f"v{VERSION}", "--dry-run")

    def test_unknown_curseforge_tag_stops_every_upload(self):
        self.assert_fails("NeoForge (loader): no such tag", "--tag", f"v{VERSION}", "--project", PROJECT,
                          missing=("NeoForge",))

    def test_missing_token_or_project(self):
        self.assert_fails("--project is required to upload", "--tag", f"v{VERSION}", "--project", "")
        os.environ.pop("CURSEFORGE_TOKEN")
        self.assert_fails("CURSEFORGE_TOKEN is not set", "--tag", f"v{VERSION}", "--check")


class RepositoryTest(unittest.TestCase):
    def test_the_current_version_can_be_released(self):
        self.assertEqual(cf.create_range(REPO), CREATES)
        version = cf.read_properties(REPO / "gradle.properties")["modVersion"]
        self.assertTrue(cf.changelog_section(REPO, version).strip())

    def test_mod_matches_the_descriptor(self):
        mod = tomllib.loads((REPO / "src/main/resources" / cf.DESCRIPTOR).read_text())["mods"][0]
        self.assertEqual((mod["modId"], mod["displayName"]), (cf.MOD_ID, cf.MOD_NAME))

    def test_workflow_pins_actions_and_keeps_the_token_in_the_publish_job(self):
        workflow = (REPO / ".github" / "workflows" / "build.yml").read_text()
        for action in re.findall(r"uses:\s*(\S+)", workflow):
            self.assertRegex(action, r"@[0-9a-f]{40}$", f"{action} is not pinned to a commit")
        build, publish = workflow.split("\n  publish:\n")
        self.assertNotIn("secrets.", build)
        self.assertIn("contents: read", build)
        self.assertIn("needs: [build, gametest]", publish)
        self.assertIn("environment: release", publish)


if __name__ == "__main__":
    unittest.main()
