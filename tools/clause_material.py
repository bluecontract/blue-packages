"""Check and export the experimental clause material for local development."""

import argparse
from dataclasses import dataclass
import json
from pathlib import Path
from tempfile import NamedTemporaryFile

from jsonschema import Draft202012Validator

from release import ROOT, digest, local, require, wire

MATERIAL_DIR = 'semantics/clause-material'
PREFIX = 'clause-material/v1'
INDEX_KEY = f'{PREFIX}/index.json'
INDEX_FORMAT = 'blue.clause-material-index/1'
MAX_CARD_BYTES = 100_000


@dataclass(frozen=True)
class Edition:
    cards: dict[str, bytes]
    clause_count: int

    def counts(self):
        return {'clauses': self.clause_count, 'support': len(self.cards) - self.clause_count}


def load(root):
    material = local(root, MATERIAL_DIR)
    folder = material / 'cards'
    require(not material.is_symlink() and not folder.is_symlink(),
            'Clause material directories cannot be symlinks')
    coverage = json.loads((material / 'adoption.json').read_bytes())['cards']
    definitions = json.loads((material / 'definitions.json').read_bytes())['definitions']
    require(bool(coverage) and coverage.keys() == definitions.keys(),
            'The adoption record and frozen definition inventory differ')
    validator = Draft202012Validator(json.loads((material / 'card.schema.json').read_bytes()))
    paths = {path.stem: path for path in sorted(folder.glob('*.json'))}
    require(paths.keys() == definitions.keys(),
            'Clause material inventory differs. Missing: ' + ', '.join(sorted(definitions.keys() - paths.keys()))
            + '. Unexpected: ' + ', '.join(sorted(paths.keys() - definitions.keys())))
    cards = {}
    for blue_id, path in paths.items():
        require(not path.is_symlink(), 'Symlink is not a clause material card: ' + blue_id)
        require(path.stat().st_size <= MAX_CARD_BYTES, 'Oversized clause material card: ' + blue_id)
        data = path.read_bytes()
        card = json.loads(data, parse_constant=reject_non_json)
        error = next(validator.iter_errors(card), None)
        if error is not None:
            raise ValueError(f'Invalid clause material {blue_id} at {error.json_path}: {error.message}')
        require(card['blueId'] == blue_id, 'Clause material filename/BlueId mismatch: ' + blue_id)
        require(card['sources']['definition'] == definitions[blue_id]['reference'],
                'Clause material definition reference differs: ' + blue_id)
        validate_topic_sources(card, card['sources'], blue_id)
        for task in card.get('taskMaterial', {}).values():
            replacement = task.get('replace', {})
            validate_topic_sources(replacement, replacement.get('sources', card['sources']), blue_id)
        require(wire(card) == data, 'Clause material JSON is not canonical: ' + blue_id)
        cards[blue_id] = data
    return Edition(cards, sum('clause' in record['roles'] for record in coverage.values()))


def reject_non_json(value):
    raise ValueError('Non-JSON number in clause material: ' + value)


def validate_topic_sources(card, sources, blue_id):
    for key, topic in card.get('semanticText', {}).get('topics', {}).items():
        require(set(topic['sources']) <= sources.keys(),
                f'Unknown source in clause material topic {key}: {blue_id}')


def export(edition, destination):
    index = {'format': INDEX_FORMAT, 'cards': {}}
    for blue_id, data in edition.cards.items():
        sha256 = digest(data).removeprefix('sha256:')
        index['cards'][blue_id] = sha256
        path = local(destination, f'{PREFIX}/{blue_id}/{sha256}.json')
        write_atomic(path, data, immutable=True)
    path = local(destination, INDEX_KEY)
    write_atomic(path, wire(index))
    return dict(edition.counts(), index=str(path))


def write_atomic(path, data, *, immutable=False):
    path.parent.mkdir(parents=True, exist_ok=True)
    stream = NamedTemporaryFile(dir=path.parent, delete=False)
    temporary = Path(stream.name)
    try:
        with stream:
            stream.write(data)
        if immutable:
            try:
                path.hardlink_to(temporary)
            except FileExistsError:
                require(not path.is_symlink() and path.read_bytes() == data,
                        'Conflicting local object: ' + str(path))
        else:
            temporary.replace(path)
    finally:
        temporary.unlink(missing_ok=True)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest='command', required=True)
    commands.add_parser('check', help='Validate the frozen clause material inventory')
    export_command = commands.add_parser('export', help='Write a local index and immutable card files')
    export_command.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    edition = load(ROOT)
    result = export(edition, args.output) if args.command == 'export' else edition.counts()
    print(json.dumps(result, indent=2))


if __name__ == '__main__':
    main()
