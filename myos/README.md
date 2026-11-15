# MyOS

MyOS Party specializes Party with myosAccountId. MyOS Customer Payment requires a recipient. MyOS Account to Account Payment requires distinct payer and recipient accounts. Either locator can be a direct account ID or a party object. Each account must map unambiguously to an existing /parties entry and admitted channel. Core bootstrap verifies account IDs against its account directory. These fields do not themselves grant authority. Selected parties and method details are copied into the PI and never follow later parent edits.

The current MyOS Party also declares `accountSigningKey`, an `Account Statement
Key` containing public `keyId` and `publicKey` Text fields. It is the account's
separate stable Ed25519 statement key, not its Reader key pair. Core binds the
authoritative account key to every mapped Party of this version before computing
the initial document identity. The authored Party can omit the concrete binding
while being prepared; a supplied binding must agree with the mapped account.
An existing document's binding is not replaced in this version. Key creation or
presence grants no signing or business authority and causes no automatic proof.
This schema requires matching Core bootstrap support; archive installation alone
does not initialize keys or qualify old runtime readers.
Its binding type specializes the native Account Statement Bootstrap type, and
this package explicitly requires that bootstrap protocol independently of Crypto.

The package emits adapter requests. It does not call a bank, move real funds, or implement a checkout website.

Four concrete instruction identities distinguish Stripe and Test adapters:
`MyOS Stripe Customer Payment Instruction`, `MyOS Test Customer Payment Instruction`,
`MyOS Stripe Account to Account Payment Instruction` and
`MyOS Test Account to Account Payment Instruction`. Customer variants inherit the
existing funding session and initiation gate unchanged. Account-to-account variants
inherit Payment Instruction with Clauses without customer funding. These identities
do not implement Stripe transfers, account debits or commission payouts, and add no
separate provider field or operation permissions.

Unpublished candidate. Authored Blue/BEX definitions are authoritative. See ../docs/payment-family.md for the tested package selection and integration boundaries.
