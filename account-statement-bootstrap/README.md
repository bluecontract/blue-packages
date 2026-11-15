# Account statement bootstrap

This native bootstrap contract binds a mapped Party's public account statement
key before initial document identity. It is independent of BEX signature
verification, so an ordinary document with the new MyOS Party requires this
support even when it has no proof guard.

The exported Account Statement Key is an ordinary public binding shape. Its
native specification metadata anchors the [binding rules](spec/public-binding-v1.md).
MyOS specializes that type and explicitly declares the package as an execution
requirement. Reseller's current publication requires MyOS, carrying the same
bootstrap requirement through its ordinary package graph.

Installing this archive does not implement its bootstrap hook, grant account
authority or sign anything. Core must reject unsupported templates before
admission and retain the compatible reader/binding support for existing plans.
The private key stays in the host's protected account-key custody. This package
contains only the public schema and identified rules, with no Crypto dependency.
