"""Regression checks for the Blockbench -> Java item-model compiler and shipped pack."""
import base64
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch
import zipfile

import generate_resourcepack as compiler


class ModelCompilerTest(unittest.TestCase):
    def test_item_center_matches_bone_pivot(self):
        cube = {"from": [0, 0, 0], "to": [2, 4, 6],
                "faces": {"north": {"uv": [0, 0, 8, 16], "texture": 0, "rotation": 90}}}
        model, shift = compiler.cube_item_model([cube], [1, 2, 3], "test", 256, 256)
        self.assertEqual([0, 0, 0], shift)
        self.assertEqual([7, 6, 5], model["elements"][0]["from"])
        self.assertEqual([9, 10, 11], model["elements"][0]["to"])
        self.assertEqual([0, 0, .5, 1], model["elements"][0]["faces"]["north"]["uv"])
        self.assertEqual(90, model["elements"][0]["faces"]["north"]["rotation"])

    def test_missing_faces_are_not_materialized(self):
        cube = {"from": [0, 0, 0], "to": [1, 1, 1],
                "faces": {"north": {"uv": [0, 0, 1, 1], "texture": None}}}
        model, _ = compiler.cube_item_model([cube], [0, 0, 0], "test", 16, 16)
        self.assertEqual({}, model["elements"][0]["faces"])
        with self.assertRaises(ValueError):
            compiler._num("query.life_time")

    def test_bundled_pack_has_every_model_texture_and_no_stale_limbs(self):
        with zipfile.ZipFile(compiler.BUNDLED_ZIP) as pack:
            self.assertIsNone(pack.testzip())
            names = set(pack.namelist())
            self.assertFalse(any("\\" in name for name in names))
            for obsolete in ("grinch_arm_left", "grinch_arm_right", "grinch_leg_left", "grinch_leg_right"):
                self.assertNotIn("assets/ultimatechristmas/models/boss/" + obsolete + ".json", names)
            self.assertNotIn("assets/ultimatechristmas/textures/entity/grinch.png", names)
            for model_id, path in compiler.bbmodels():
                source = json.loads(Path(path).read_text(encoding="utf8"))
                expected_texture = base64.b64decode(source["textures"][0]["source"].split(",")[1])
                texture_path = "assets/ultimatechristmas/textures/item/" + model_id + ".png"
                self.assertEqual(expected_texture, pack.read(texture_path))
                rig = json.loads((Path(compiler.RIGS_DIR) / (model_id + ".json")).read_text())
                for bone in rig["bones"]:
                    if bone["model"] is None:
                        continue
                    namespace, key = bone["model"].split(":")
                    item = json.loads(pack.read("assets/" + namespace + "/items/" + key + ".json"))
                    self.assertEqual(bone["model"], item["model"]["model"])
                    model = json.loads(pack.read("assets/" + namespace + "/models/" + key + ".json"))
                    for element in model["elements"]:
                        for axis in range(3):
                            self.assertLessEqual(element["from"][axis], element["to"][axis])
                            self.assertGreaterEqual(element["from"][axis], -16)
                            self.assertLessEqual(element["to"][axis], 32)
                        for face in element["faces"].values():
                            self.assertTrue(all(0 <= value <= 16 for value in face["uv"]))
                    self.assertEqual("ultimatechristmas:item/" + model_id, model["textures"]["0"])

    def test_legacy_pack_preserves_modern_and_resolves_all_bones(self):
        with zipfile.ZipFile(compiler.BUNDLED_ZIP) as modern, zipfile.ZipFile(compiler.LEGACY_ZIP) as legacy:
            self.assertIsNone(legacy.testzip())
            self.assertEqual(64, json.loads(modern.read("pack.mcmeta"))["pack"]["pack_format"])
            meta = json.loads(legacy.read("pack.mcmeta"))["pack"]
            self.assertEqual(46, meta["pack_format"])
            self.assertEqual([34, 46], meta["supported_formats"])
            atlas = json.loads(legacy.read("assets/minecraft/atlases/blocks.json"))
            textures = {source.get("resource") for source in atlas["sources"]}
            paper = json.loads(legacy.read("assets/minecraft/models/item/paper.json"))
            overrides = {entry["model"]: entry["predicate"]["custom_model_data"] for entry in paper["overrides"]}
            self.assertEqual(len(overrides), len(set(overrides.values())))
            for model_id, _ in compiler.bbmodels():
                self.assertIn("ultimatechristmas:item/" + model_id, textures)
                texture = "assets/ultimatechristmas/textures/item/" + model_id + ".png"
                self.assertEqual(modern.read(texture), legacy.read(texture))
                rig = json.loads((Path(compiler.RIGS_DIR) / (model_id + ".json")).read_text())
                for bone in rig["bones"]:
                    key = bone["model"]
                    if key is None:
                        continue
                    namespace, name = key.split(":")
                    prefix = "assets/" + namespace
                    source = prefix + "/models/" + name + ".json"
                    self.assertEqual(modern.read(source), legacy.read(source))
                    self.assertEqual(modern.read(source), legacy.read(prefix + "/models/item/" + name + ".json"))
                    definition = json.loads(legacy.read(prefix + "/items/" + name + ".json"))
                    self.assertEqual({"type": "minecraft:model", "model": key}, definition["model"])
                    self.assertEqual(compiler.legacy_model_id(key), overrides[key])

    def test_wearable_hats_in_modern_and_legacy_packs(self):
        with zipfile.ZipFile(compiler.BUNDLED_ZIP) as modern, zipfile.ZipFile(compiler.LEGACY_ZIP) as legacy:
            overrides = {entry["model"]: entry["predicate"]["custom_model_data"]
                         for entry in json.loads(legacy.read("assets/minecraft/models/item/paper.json"))["overrides"]}
            for name in ("santa_hat", "elf_hat", "snow_crown"):
                model = "boss/hat_" + name
                key = "ultimatechristmas:" + model
                root = "assets/ultimatechristmas/"
                path = root + "models/" + model + ".json"
                geometry = json.loads(modern.read(path))
                self.assertGreaterEqual(len(geometry["elements"]), 5)
                self.assertIn("head", geometry["display"])
                self.assertEqual(key, json.loads(modern.read(root + "items/" + model + ".json"))["model"]["model"])
                self.assertEqual(modern.read(path), legacy.read(path))
                self.assertEqual(modern.read(path), legacy.read(root + "models/item/" + model + ".json"))
                self.assertEqual(compiler.legacy_model_id(key), overrides[key])

    def test_expansion_bosses_have_complete_rigs(self):
        required = {"idle", "walk", "run", "attack", "spawn", "hurt", "death",
                    "rage", "victory", "summon", "roar", "frost", "leap"}
        special = {"krampus": {"claw_swipe", "chain_pull", "ground_slam", "horn_charge"},
                   "frost_monarch": {"ice_slash", "ice_lance", "glacial_burst", "frozen_prison"}}
        for boss in ("krampus", "frost_monarch"):
            source = json.loads((Path(compiler.MODELS_DIR) / (boss + ".bbmodel")).read_text())
            rig = json.loads((Path(compiler.RIGS_DIR) / (boss + ".json")).read_text())
            self.assertGreaterEqual(len(source["elements"]), 60)
            self.assertGreaterEqual(len(rig["bones"]), 15)
            self.assertEqual(required | special[boss], set(rig["animations"]))
            bone_names = {bone["name"] for bone in rig["bones"]}
            for clip in rig["animations"].values():
                self.assertGreater(clip["length"], 0)
                self.assertTrue(clip["bones"])
                self.assertTrue(set(clip["bones"]).issubset(bone_names))
                for channels in clip["bones"].values():
                    for frames in channels.values():
                        self.assertTrue(all(0 <= frame[0] <= clip["length"] + 1e-6 for frame in frames))
            self.assertTrue(rig["animations"]["death"]["hold"])
            self.assertTrue(rig["animations"]["walk"]["loop"])
            # -Z faces forward; positive arm pitch moves a hanging hand forward,
            # negative torso pitch leans an upright body forward.
            run = rig["animations"]["run"]["bones"]
            self.assertTrue(all(frame[1] < 0 for frame in run["body"]["rotation"]))
            attack = rig["animations"]["attack"]
            arm = attack["bones"]["arm_right"]["rotation"]
            self.assertGreater(max(frame[1] for frame in arm), 55)
            self.assertEqual(0, arm[-1][1])
            for side in ("left", "right"):
                self.assertIn("position", rig["animations"]["walk"]["bones"]["leg_" + side])
            if boss == "krampus":
                self.assertLess(min(frame[1] for frame in rig["animations"]["roar"]["bones"]["jaw"]["rotation"]), -20)
            else:
                strike = max(arm, key=lambda frame: frame[0] == attack["length"] / 2)
                weapon = min(attack["bones"]["weapon"]["rotation"], key=lambda frame: abs(frame[0] - strike[0]))
                self.assertLess(weapon[1], -90)

    def test_zip_bytes_do_not_change_with_file_timestamps(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            source = root / "pack"
            source.mkdir()
            file = source / "pack.mcmeta"
            file.write_text('{"pack":{"pack_format":64}}')
            output = root / "pack.zip"
            with patch.object(compiler, "PACK_DIR", str(source)), patch.object(compiler, "BUNDLED_ZIP", str(output)):
                compiler.zip_pack()
                before = output.read_bytes()
                os.utime(file, (100000, 100000))
                compiler.zip_pack()
                self.assertEqual(before, output.read_bytes())


if __name__ == "__main__":
    unittest.main()
