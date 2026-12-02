import json
from pathlib import Path
import tempfile
import unittest

import clause_material as material
from release import ROOT, wire

BLUE_ID = '9QGLBqYRo7jsyf2ke13vgzpss1V8t2QrAumMwX8aUpmj'
DEFINITION = 'clause-activation/dist/package.bluepkg::package-records.json#/' + BLUE_ID


class ClauseMaterialTests(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        folder = self.root / material.MATERIAL_DIR
        self.path = folder / 'cards' / (BLUE_ID + '.json')
        self.path.parent.mkdir(parents=True)
        schema = ROOT / material.MATERIAL_DIR / 'card.schema.json'
        (folder / schema.name).write_bytes(schema.read_bytes())
        (folder / 'adoption.json').write_bytes(wire({'cards': {BLUE_ID: {'roles': ['clause']}}}))
        (folder / 'definitions.json').write_bytes(wire({'definitions': {BLUE_ID: {'reference': DEFINITION}}}))
        self.card = {
            'format': 'blue.clause-material/2',
            'blueId': BLUE_ID,
            'materialRevision': 1,
            'name': 'Activation Clause',
            'semanticText': {'summary': 'Prepare party activation.', 'topics': {
                'admission': {'text': 'Admission depends on the configured parties.', 'sources': ['definition']}
            }},
            'sources': {'definition': DEFINITION},
        }

    def test_inventory_and_definition_remain_bound_to_the_frozen_snapshot(self):
        with self.assertRaisesRegex(ValueError, 'Missing: ' + BLUE_ID):
            material.load(self.root)
        self.card['sources']['definition'] = DEFINITION.replace('clause-activation', 'clause-payment')
        self.path.write_bytes(wire(self.card))
        with self.assertRaisesRegex(ValueError, 'definition reference differs'):
            material.load(self.root)

    def test_rejects_task_labels_on_shared_topics(self):
        self.card['semanticText']['topics']['admission']['tasks'] = ['terms']
        self.path.write_bytes(wire(self.card))
        with self.assertRaisesRegex(ValueError, r'\.semanticText\.topics\.admission.*tasks'):
            material.load(self.root)

    def test_rejects_unknown_topic_source(self):
        self.card['semanticText']['topics']['admission']['sources'] = ['defintion']
        self.path.write_bytes(wire(self.card))
        with self.assertRaisesRegex(ValueError, 'Unknown source in clause material topic admission'):
            material.load(self.root)

    def test_export_is_repeatable_and_keeps_old_bytes_after_a_card_edit(self):
        self.path.write_bytes(wire(self.card))
        destination = self.root / 'export'
        first = material.load(self.root)
        index_path = Path(material.export(first, destination)['index'])
        first_index = index_path.read_bytes()
        material.export(first, destination)
        self.assertEqual(first_index, index_path.read_bytes())
        first_hash = json.loads(first_index)['cards'][BLUE_ID]

        self.card['semanticText']['summary'] = 'Prepare activation for the configured parties.'
        self.card['materialRevision'] = 2
        self.path.write_bytes(wire(self.card))
        second = material.load(self.root)
        material.export(second, destination)
        second_hash = json.loads(index_path.read_bytes())['cards'][BLUE_ID]

        self.assertNotEqual(first_hash, second_hash)
        for edition, sha256 in ((first, first_hash), (second, second_hash)):
            path = destination / material.PREFIX / BLUE_ID / (sha256 + '.json')
            self.assertEqual(path.read_bytes(), edition.cards[BLUE_ID])
        self.assertEqual([], list(destination.glob('*.json')))
