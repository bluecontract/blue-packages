"""Publication contracts; native behavior and admission are qualified by Core."""
import hashlib
import json
from pathlib import Path
import unittest
import zipfile

import yaml


ROOT = Path(__file__).resolve().parents[1]


def manifest(name):
    return json.loads((ROOT / name / 'dist/package.json').read_text())


def exports(value):
    return {row['name']: row['blueId'] for row in value['exports']}


class AccountStatementCryptoPublicationTest(unittest.TestCase):
    def test_party_adds_a_public_binding_without_changing_parties(self):
        party = yaml.safe_load((ROOT / 'myos/types/party.blue').read_text())
        binding = yaml.safe_load((ROOT / 'myos/types/account-statement-key.blue').read_text())
        native_binding = yaml.safe_load((ROOT / 'account-statement-bootstrap/types/account-statement-key.blue').read_text())
        self.assertEqual('Parties/Party', party['type'])
        self.assertEqual({'type': 'MyOS/Account Statement Key'}, party['accountSigningKey'])
        self.assertEqual('AccountStatementBootstrap/Account Statement Key', binding['type'])
        self.assertEqual({'type': 'Text'}, native_binding['keyId'])
        self.assertEqual({'type': 'Text'}, native_binding['publicKey'])
        # Authoring before Core bootstrap may omit concrete binding values.
        self.assertNotIn('value', native_binding['keyId'])
        self.assertNotIn('value', native_binding['publicKey'])
        self.assertEqual({'name', 'description', 'keyId', 'publicKey'}, set(native_binding))
        current = exports(manifest('myos'))
        self.assertIn('Account Statement Key', current)
        self.assertNotEqual('BMz54jViTSnnyfhug3rnuD81or6AekswsVrwyV3ZXLid', current['MyOS Party'])
        self.assertEqual('6b2N7jeMR7xLFS6g91W9saYvPM1FMjV1UNiqk8WEWqVG',
                         manifest('myos')['imports']['Parties']['packageBlueId'])

    def test_crypto_has_its_own_exact_protocol_with_only_language_and_bex(self):
        source = json.loads((ROOT / 'blue-crypto/blue-package.yaml').read_text())
        schema = yaml.safe_load((ROOT / 'blue-crypto/types/ed25519-verify.blue').read_text())
        self.assertEqual({'Language', 'BEX'}, set(source['imports']))
        self.assertEqual(['BEX'], source['executionRequires'])
        self.assertEqual({'bex': 'BEX'}, source['protocol']['requires'])
        for field in ('publicKey', 'message', 'signature'):
            self.assertEqual({}, schema[field], 'Operands must admit BEX expression objects')
        current = manifest('blue-crypto')
        self.assertEqual({'Language', 'BEX'}, set(current['imports']))
        self.assertEqual({'Ed25519 Verify'}, set(exports(current)))
        self.assertNotEqual('6P98bLNKcsNPUovBBsLu6W3BQnrg6F8TPjhbZhegrDSL',
                            exports(current)['Ed25519 Verify'])
        semantic = current['semanticPackages'][current['packageBlueId']]
        required = {row['blueId'] for row in semantic['declaredRequirements']}
        self.assertIn(current['protocol'], required)
        self.assertIn(manifest('blue-bex')['protocol'], required)
        specification = current['semanticSpecifications'][current['protocol']]
        self.assertEqual({'bex'}, set(specification['requires']))
        self.assertEqual(manifest('blue-bex')['protocol'],
                         specification['requires']['bex']['blueId'])

    def test_bootstrap_requirement_propagates_without_crypto(self):
        source = json.loads((ROOT / 'account-statement-bootstrap/blue-package.yaml').read_text())
        self.assertEqual({'Language'}, set(source['imports']))
        self.assertEqual([], source['executionRequires'])
        self.assertEqual({}, source['protocol']['requires'])
        bootstrap = manifest('account-statement-bootstrap')
        protocol = bootstrap['protocol']
        self.assertEqual({'Language'}, set(bootstrap['imports']))
        for name in ('myos', 'clause-reseller'):
            current = manifest(name)
            semantic = current['semanticPackages'][current['packageBlueId']]
            self.assertIn(protocol, {row['blueId'] for row in semantic['declaredRequirements']})
            self.assertNotIn('Crypto', current['imports'])
        crypto = manifest('blue-crypto')
        semantic = crypto['semanticPackages'][crypto['packageBlueId']]
        self.assertNotIn(protocol, {row['blueId'] for row in semantic['declaredRequirements']})
        rules = ROOT / 'account-statement-bootstrap/spec/public-binding-v1.md'
        frozen = json.loads(rules.with_name('frozen.json').read_text())
        self.assertEqual('sha256:' + hashlib.sha256(rules.read_bytes()).hexdigest(),
                         frozen['spec/public-binding-v1.md'])

    def test_rules_and_public_conformance_data_are_pinned(self):
        package = ROOT / 'blue-crypto'
        rule = 'spec/ed25519-verify-v1.md'
        expected = 'sha256:' + hashlib.sha256((package / rule).read_bytes()).hexdigest()
        self.assertEqual({rule: expected}, json.loads((package / 'spec/frozen.json').read_text()))
        cases = json.loads((package / 'conformance/ed25519-verify-v1.json').read_text())
        self.assertFalse(cases['privateMaterialIncluded'])
        self.assertEqual('blue-crypto-ed25519-conformance/1', cases['format'])
        rows = {row['id']: row for row in cases['cases']}
        self.assertEqual(len(rows), len(cases['cases']))
        self.assertEqual({'result': True, 'nativeGas': 5000}, rows['rfc8032-empty-message']['expect'])
        self.assertEqual(70536, rows['maximum-message']['expect']['nativeGas'])
        self.assertEqual(70537, rows['one-byte-oversize']['expect']['nativeGas'])
        self.assertEqual(70537, rows['encoder-overflow']['expect']['nativeGas'])
        for key in ('noncanonical-key-bits', 'noncanonical-signature-bits', 'padded-key',
                    'padded-signature', 'invalid-key-alphabet', 'invalid-signature-size'):
            self.assertIs(False, rows[key]['expect']['result'])
        semantic = manifest('blue-crypto')
        semantic = semantic['semanticPackages'][semantic['packageBlueId']]
        self.assertEqual(expected, semantic['documentation'][rule]['sha256'])

    def test_old_archives_and_native_foundations_remain_exact(self):
        pins = json.loads((ROOT / 'PACKAGE-SOURCES.json').read_text())['retainedArchives']
        retained = {row['path']: row for row in pins}
        expected = {
            'myos': ('DpMJRTCbqSdwrWEXyEpMAKfr5oKX9sdA6ZGqiorTYine',
                     'f0e7d8d66df16a46bcaa886a0dae323d01dd382651b59a3a71618ad1d6fe29fb'),
            'clause-reseller': ('4jCp51k6cZo2Ev4mHh4a66CFsfmrZANa2MaJHSNsopYD',
                               '85ced6ceabfd86e774ed15428cc4e403ff09f3fb80bf38b97ba98127716ab247'),
        }
        for name, (identity, sha) in expected.items():
            relative = 'retained/account-statement-pre-v1/' + name + '/package.bluepkg'
            pin = retained[relative]
            self.assertEqual(identity, pin['packageBlueId'])
            self.assertEqual('sha256:' + sha, pin['archiveSha256'])
            self.assertEqual(sha, hashlib.sha256((ROOT / relative).read_bytes()).hexdigest())
            with zipfile.ZipFile(ROOT / relative) as archive:
                old = json.loads(archive.read('package.json'))
            self.assertEqual(identity, old['packageBlueId'])
            self.assertNotEqual(identity, manifest(name)['packageBlueId'])
        for name, sha in {
            'blue-parties': '25c3fdc85d4933e1235e32faf5b81fbe0d4fafb16d6ea7e2013f2632e6dc9fa2',
            'blue-coordination': '9bcaff8df7fe0a695c7b31461f335a198813e06737c324971594980d8cfdebfb',
        }.items():
            self.assertEqual(sha, hashlib.sha256((ROOT / name / 'dist/package.bluepkg').read_bytes()).hexdigest())


if __name__ == '__main__':
    unittest.main()
