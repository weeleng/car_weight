"""Validate all CP-04 schemas and responses with fixed external references."""
import json
from pathlib import Path
import unittest
from jsonschema import Draft202012Validator, FormatChecker
from referencing import Registry, Resource


class Contract(unittest.TestCase):
    def test_vectors(self):
        root=Path(__file__).resolve().parents[2]/'contracts'
        files=[*root.joinpath('cp-04').glob('*.schema.json'),root/'cp-03/identity.schema.json']
        resources={}
        for p in files:
            source=json.loads(p.read_text())
            uri='https://example.invalid/'+str(p.relative_to(root))
            resources[uri]=dict(source,**{'$id':uri})
            Draft202012Validator.check_schema(resources[uri])
        registry=Registry().with_resources((k,Resource.from_contents(v)) for k,v in resources.items())
        examples=json.loads((root/'cp-04/vectors.json').read_text())
        for kind,items in [('commit-result',('unknown','committed')),('outbox-event',('outbox',)),('batch-result',('batch',))]:
            validator=Draft202012Validator(resources['https://example.invalid/cp-04/'+kind+'.schema.json'],
                                            registry=registry,format_checker=FormatChecker())
            for item in items:
                validator.validate(examples[item])
            if kind=='commit-result':
                self.assertFalse(validator.is_valid(examples['invalid']))
                self.assertFalse(validator.is_valid(dict(examples['unknown'],status='COMMITTED')))


if __name__=='__main__':
    unittest.main(verbosity=2)
