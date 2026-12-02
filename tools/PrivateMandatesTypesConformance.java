import blue.language.next.*;
import java.nio.file.*;
import java.util.*;

/** Native Language conformance for the private-mandates schemas; Core qualifies execution. */
public final class PrivateMandatesTypesConformance {
  /**
   * Identities of the default (Access Events) edition. The package is additive: the Coordination and
   * Mandates publications it requires must still carry exactly these, so a document with an evidence
   * channel consumes the same signed timelines as every other document.
   */
  static final Map<String, String> DEFAULT = Map.ofEntries(
      Map.entry("Coordination", "4gmSjwn3DCYBVeDieXxuXgsPvvz2dU6ovFXnnuyv2RjA"),
      Map.entry("Coordination/Timeline Channel", "GCd3gAEibsaZi1vdhFhTSfRch1HPruFcE1pgm9eAMKwy"),
      Map.entry("Coordination/Public Timeline Channel", "BvtgU3qxEP7vTPD7vTwC1qTdvWSBwwxsaA4j6xkyqbJt"),
      Map.entry("Coordination/Signed Timeline", "EzfsjTUabtmb2KAMy7LHDrM9ffQzbx7JvXsGVSr6wh73"),
      Map.entry("Coordination/Timeline Entry", "G4dok8HLuBFPutTwD4h71y3y6ph7esA6qJGtDvoYAxKV"),
      Map.entry("Coordination/Timeline Provider", "AT9pX83cgt2mw9EPutC3dHKeWU8Ruj4TXB2cbTkBRxS7"),
      Map.entry("Coordination/Provider Descriptor", "kqnzQTYbwKbwvRTR4GT8P1WTfCY7EW6GKizMGT6VwNs"),
      Map.entry("Coordination/Provider Attestation", "2Ap8D4xbzPNtCTe4jcFAJR4rLbef4ZzoPuPKiYqiqcwy"),
      Map.entry("Coordination/Timeline Completeness Guarantee", "2j2ZNTZnv3w6GC3XxoUG7pe35gVHJLaKqiHQjdHXAcHH"),
      Map.entry("Coordination/Timeline Attestation", "CSm4Ph8vD14hyE1Yhb2fNpNiBqGPEJ6tTcVvrVRFaGyk"),
      Map.entry("Coordination/Timeline Range Evidence", "Hh9pViBbBJw3zP7a19oJDwG9pZVCoGNqF6MYHmRfpjXo"),
      Map.entry("Coordination/Timeline Successor Evidence", "HKipW4hQAiDPfDX6oMH25LERWurv9vDnTbywQ2siDvcz"),
      Map.entry("Coordination/Ed25519 Public Key", "4QJmKi3QsZcU5MmoScSdruB5fayT8ykSNdZ3C3jKJx9e"),
      Map.entry("Mandates", "4kaMxybWTTeTpkzUtoYVUPk8dUo3HxKM5MG5joxN6LFL"),
      Map.entry("Mandates/Authority", "AypmNprcDHuFc293hkDJFJ91GKtwbH7mDiCii8hmUBjP"),
      Map.entry("Mandates/Mandate Authority", "2YnsAG44Sg9Q9XrzUe9Yz5PNXkHuxDcpvv4Wv4QNysTe"));
  /** BlueIds of content that no mounted package holds. */
  static final String UNHELD = "HHsCUAybKPWQJesQCSrpk6dpppjiii7tyz9vaWavMdP5", UNHELD_MANDATE = "CGJTGJvfh4TTFeawShQyeTXa3xzwNxz3UnQmSnwJEtTC";
  static final String HEX = "ab".repeat(32);

  @SuppressWarnings("unchecked")
  static Map<String, Object> map(Object value) { return (Map<String, Object>) value; }
  static void require(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
  }
  static Map<String, Object> with(Map<String, Object> base, String field, Object value) {
    var copy = new TreeMap<>(base);
    if (value == null) copy.remove(field); else copy.put(field, value);
    return copy;
  }
  static final List<String> MISMATCHES = new ArrayList<>();
  /** Admission result of one value: "Admitted", or outcome and category of the Language failure. */
  static String outcome(Blue blue, Object value) {
    try {
      blue.createJson(WireData.write(value));
      return "Admitted";
    } catch (Failure failure) {
      return failure.outcome().get("outcome") + "/" + failure.category();
    }
  }
  /** Asserts the exact Language behaviour, not merely success or any failure, and records it. */
  static void expect(Blue blue, Map<String, Object> log, String what, Object value, String expected) {
    String actual = outcome(blue, value);
    if (!expected.equals(actual)) MISMATCHES.add(what + ": expected " + expected + ", got " + actual);
    require(log.put(what, actual) == null, "Duplicate case: " + what);
  }
  static String admitted(Blue blue, String what, Object value) {
    try {
      return blue.createJson(WireData.write(value)).blueId();
    } catch (Failure failure) {
      throw new AssertionError("Valid " + what + " was rejected: " + failure.category() + " " + failure.getMessage());
    }
  }
  static void descends(Blue blue, String what, String type, String ancestor) {
    require(NativeRuntime.ancestry(type, new NativeRuntime(blue)).contains(ancestor), what + " must extend its base type");
  }

  /**
   * A real test vector of Private Mandates section 8 for this publication: the values of the worked
   * example of section 8.5 with the real channel type, the statement node, its final id (the statement
   * id), the signing input and the signature with the secret key of RFC 8032 section 7.1 test 1. The
   * spec cannot carry it: the statement id depends on the BlueId of Mandate Statement, which names the
   * rules text.
   */
  static Map<String, Object> statementVector(Blue blue, BluePackage privateMandates) throws Exception {
    var node = new TreeMap<String, Object>(Map.of("type", "PrivateMandates/Mandate Statement",
        "channelType", privateMandates.exportId("Timeline Channel with Evidence"),
        "targetState", "HK1RiEymW5yYZy6Y6cquarWa3ncst4EhanHeVvVB1cso",
        "entry", "HJTyj4yKfEkbZRULXBUmD1mbzibnTeERNVuYfyRXenur",
        "mandateCommitment", "7dbabc5e4f68a135a0d7044a4bf56f4c6203a9636ac67fb9b5727240fc29279d",
        "mandateProcessorKey", "3d4017c3e843895a92b70aa74d1b7ebc9c982ccf2ec4968cc0cd55f12af4660c",
        "statementCommitment", "c72990a40f78bc73e769a7bd0bd0cddb35371d9ec227f4ca1c5843f4b115066c",
        "verdict", true));
    String id = blue.createJson(WireData.write(node)).blueId();
    var wire = new TreeMap<String, Object>(node);
    wire.put("type", Map.of("blueId", privateMandates.exportId("Mandate Statement")));
    require(id.equals(blue.createJson(WireData.write(wire)).blueId()), "The alias and the BlueId of the type give one statement id");
    byte[] input = ("blue.private-mandates.statement\n" + id).getBytes(java.nio.charset.StandardCharsets.US_ASCII);
    var key = java.security.KeyFactory.getInstance("Ed25519").generatePrivate(new java.security.spec.EdECPrivateKeySpec(
        java.security.spec.NamedParameterSpec.ED25519,
        HexFormat.of().parseHex("9d61b19deffd5a60ba844af492ec2cc44449c5697b326919703bac031cae7f60")));
    var signer = java.security.Signature.getInstance("Ed25519");
    signer.initSign(key);
    signer.update(input);
    var vector = new TreeMap<String, Object>();
    vector.put("statement", wire);
    vector.put("statementId", id);
    vector.put("signingInputSha256", HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256").digest(input)));
    vector.put("statementSignerKey", "d75a980182b10ab7d54bfed3c964073a0ee172f3daa62325af021a68f707511a");
    vector.put("signature", HexFormat.of().formatHex(signer.sign()));
    return vector;
  }

  public static void main(String[] args) throws Exception {
    Path root = Path.of(args[0]);
    var open = new TreeMap<String, BluePackage>();
    for (var mount : Map.of("Language", "blue-language", "BEX", "blue-bex", "Contracts", "blue-contracts",
        "Coordination", "blue-coordination", "Mandates", "blue-mandates",
        "PrivateMandates", "blue-private-mandates").entrySet())
      open.put(mount.getKey(), BluePackage.open(root.resolve(mount.getValue() + "/dist/package.bluepkg")));
    var coordination = open.get("Coordination");
    var mandates = open.get("Mandates");
    var privateMandates = open.get("PrivateMandates");
    require(privateMandates.exports().keySet().equals(Set.of("Timeline Channel with Evidence", "Statement Entry",
        "Mandate Statement", "Rejection Entry", "Mandate Commitment Authority", "Mandate State Attestation")),
        "Private Mandates exports changed: " + privateMandates.exports().keySet());
    // The required publications are the default edition's, with their exact identities.
    for (var row : DEFAULT.entrySet()) {
      String[] name = row.getKey().split("/", 2);
      var publication = open.get(name[0]);
      String actual = name.length == 1 ? publication.blueId() : publication.exportId(name[1]);
      require(row.getValue().equals(actual), "Default-edition identity changed: " + row.getKey() + " is " + actual);
    }
    // The package redefines nothing of Coordination or Mandates.
    for (String name : privateMandates.exports().keySet())
      require(!mandates.exports().containsKey(name) && !coordination.exports().containsKey(name),
          "Extension must not redefine a required export: " + name);

    var bundle = PackageBundle.builder();
    open.forEach(bundle::mount);
    try (Blue blue = Blue.builder().packages(bundle.build()).build()) {
      descends(blue, "Timeline Channel with Evidence", privateMandates.exportId("Timeline Channel with Evidence"),
          coordination.exportId("Timeline Channel"));
      descends(blue, "Mandate Commitment Authority", privateMandates.exportId("Mandate Commitment Authority"),
          mandates.exportId("Authority"));
      require(!NativeRuntime.ancestry(privateMandates.exportId("Mandate Commitment Authority"), new NativeRuntime(blue))
          .contains(mandates.exportId("Mandate Authority")), "The commitment claim must not be a Mandate Authority");

      // A type-only node is unvalued; a required actor needs identifying content.
      Map<String, Object> actor = Map.of("type", "Coordination/Principal Actor", "displayName", "Holder");
      Map<String, Object> provider = Map.of("type", "Coordination/Timeline Provider",
          "endpoint", "https://provider.example", "publicKey", HEX);
      Map<String, Object> timeline = Map.of("type", "Coordination/Signed Timeline", "provider", provider,
          "publicRead", false, "url", "https://provider.example/timelines/operations");
      Map<String, Object> evidenceTimeline = with(timeline, "url", "https://provider.example/timelines/evidence");
      Map<String, Object> channel = Map.of("type", "PrivateMandates/Timeline Channel with Evidence",
          "actor", actor, "timeline", timeline, "evidenceTimeline", evidenceTimeline,
          "statementSignerKey", "cd".repeat(32), "mandateProcessorKey", "ef".repeat(32));
      Map<String, Object> authority = Map.of("type", "PrivateMandates/Mandate Commitment Authority",
          "actor", actor, "mandateCommitment", HEX);
      // References by content BlueId. These two targets are content the mounted packages provide.
      Map<String, Object> document = Map.of("blueId", coordination.exportId("Timeline Channel"));
      Map<String, Object> operationEntry = Map.of("blueId", coordination.exportId("Timeline Entry"));
      // A statement: a Mandate Statement node with its seven values, and the 128 hex characters of a signature.
      Map<String, Object> said = new TreeMap<>(Map.of("type", "PrivateMandates/Mandate Statement",
          "channelType", privateMandates.exportId("Timeline Channel with Evidence"),
          "targetState", coordination.exportId("Timeline Channel"), "entry", coordination.exportId("Timeline Entry") + "#3",
          "mandateCommitment", HEX, "mandateProcessorKey", "ef".repeat(32), "statementCommitment", "12".repeat(32),
          "verdict", true));
      Map<String, Object> statement = Map.of("type", "PrivateMandates/Statement Entry", "statement", said,
          "signature", "5e".repeat(64));
      Map<String, Object> rejection = Map.of("type", "PrivateMandates/Rejection Entry",
          "document", document, "operationEntry", operationEntry);

      final String ADMITTED = "Admitted", SCHEMA = "Invalid/SchemaViolation", TYPE = "Invalid/TypeCompatibilityViolation",
          INCOMPLETE = "Incomplete/ProviderUnavailable";
      Map<String, Object> unavailable = Map.of("blueId", UNHELD);
      Map<String, Object> typeOnlyMandate = Map.of("type", "Mandates/Operation Mandate");

      var ids = new TreeMap<String, Object>();
      ids.put("channel", admitted(blue, "channel", channel));
      ids.put("authority", admitted(blue, "authority", authority));
      ids.put("statementEntry", admitted(blue, "statement entry", statement));
      ids.put("mandateStatement", admitted(blue, "mandate statement", said));
      ids.put("rejectionEntry", admitted(blue, "rejection entry", rejection));
      admitted(blue, "plain timeline channel",
          Map.of("type", "Coordination/Timeline Channel", "actor", actor, "timeline", timeline));

      // 1. What the schemas reject, with the exact failure kind.
      var schema = new TreeMap<String, Object>();
      // The channel: three required fields beside the inherited ones, two keys of fixed length.
      for (String field : List.of("evidenceTimeline", "statementSignerKey", "mandateProcessorKey", "timeline", "actor"))
        expect(blue, schema, "channel without " + field, with(channel, field, null), SCHEMA);
      expect(blue, schema, "channel with a short signer key", with(channel, "statementSignerKey", "ef"), SCHEMA);
      expect(blue, schema, "channel with a short mandate processor key", with(channel, "mandateProcessorKey", "ef"), SCHEMA);
      expect(blue, schema, "channel with an integer signer key", with(channel, "statementSignerKey", 7), TYPE);
      expect(blue, schema, "authority without commitment", with(authority, "mandateCommitment", null), SCHEMA);
      expect(blue, schema, "authority without holder", with(authority, "actor", null), SCHEMA);
      expect(blue, schema, "authority with a short commitment", with(authority, "mandateCommitment", "ab"), SCHEMA);
      expect(blue, schema, "authority with an integer commitment", with(authority, "mandateCommitment", 7), TYPE);
      expect(blue, schema, "authority with a clear mandate text", with(authority, "mandate", "someMandateBlueId"), SCHEMA);
      expect(blue, schema, "authority with a valued mandate object", with(authority, "mandate", Map.of("a", 1)), SCHEMA);
      expect(blue, schema, "authority with another valued field", with(authority, "note", "x"), SCHEMA);
      Map<String, Object> operationTimelineEntry = Map.of("type", "Coordination/Timeline Entry", "actor", actor,
          "timeline", timeline, "timestamp", 200, "message", Map.of("type", "Contracts/Operation Request",
              "channel", "ownerChannel", "operation", "approve"), "onBehalfOf", authority);
      expect(blue, schema, "timeline entry with a commitment authority", operationTimelineEntry, ADMITTED);
      // A claim the schema rejects makes the whole entry inadmissible: existing Coordination behaviour.
      expect(blue, schema, "timeline entry whose commitment authority has a valued mandate",
          with(operationTimelineEntry, "onBehalfOf", with(authority, "mandate", "someMandateBlueId")), SCHEMA);

      // 2. The commitment authority schema limits valued fields but does not close the field set.
      // These claims are admitted; the processor rule (fields exactly actor and mandateCommitment) rejects them.
      var authorityNative = new TreeMap<String, Object>();
      expect(blue, authorityNative, "mandate carrying only a type", with(authority, "mandate", typeOnlyMandate), ADMITTED);
      expect(blue, authorityNative, "mandate as a reference that resolves",
          with(authority, "mandate", Map.of("blueId", mandates.exportId("Mandate"))), ADMITTED);
      expect(blue, authorityNative, "another field carrying only a type",
          with(authority, "note", Map.of("type", "Text")), ADMITTED);
      expect(blue, authorityNative, "timeline entry whose claim has a type-only mandate",
          with(operationTimelineEntry, "onBehalfOf", with(authority, "mandate", typeOnlyMandate)), ADMITTED);
      // Not a schema rejection: an unavailable reference target leaves admission incomplete.
      expect(blue, authorityNative, "mandate as a reference whose content is unavailable",
          with(authority, "mandate", Map.of("blueId", UNHELD_MANDATE)), INCOMPLETE);

      // 3. Entries that conform to their schemas (Rejection Entry's is open; Statement Entry's and Mandate
      // Statement's type their fields) and are not well formed: admitted as Blue content, skipped by the processor.
      var skipped = new TreeMap<String, Object>();
      expect(blue, skipped, "statement entry with an extra field", with(statement, "note", "x"), ADMITTED);
      expect(blue, skipped, "statement entry with a document field", with(statement, "document", document), ADMITTED);
      expect(blue, skipped, "statement entry without statement", with(statement, "statement", null), ADMITTED);
      expect(blue, skipped, "statement entry without signature", with(statement, "signature", null), ADMITTED);
      expect(blue, skipped, "statement entry whose statement has no type", with(statement, "statement", with(said, "type", null)), ADMITTED);
      expect(blue, skipped, "statement with an extra field", with(statement, "statement", with(said, "note", "x")), ADMITTED);
      for (String field : List.of("channelType", "targetState", "entry", "mandateCommitment", "mandateProcessorKey",
          "statementCommitment", "verdict"))
        expect(blue, skipped, "statement without " + field, with(statement, "statement", with(said, field, null)), ADMITTED);
      expect(blue, skipped, "statement whose commitment is upper-case hex",
          with(statement, "statement", with(said, "mandateCommitment", "AB".repeat(32))), ADMITTED);
      expect(blue, skipped, "statement entry with a short signature", with(statement, "signature", "5e"), ADMITTED);
      expect(blue, skipped, "statement entry with an upper-case signature", with(statement, "signature", "5E".repeat(64)), ADMITTED);
      expect(blue, skipped, "statement entry with only its type", Map.of("type", "PrivateMandates/Statement Entry"), ADMITTED);
      expect(blue, skipped, "mandate statement with only its type", Map.of("type", "PrivateMandates/Mandate Statement"), ADMITTED);
      expect(blue, skipped, "rejection with an extra field", with(rejection, "reason", "x"), ADMITTED);
      expect(blue, skipped, "rejection without document", with(rejection, "document", null), ADMITTED);
      expect(blue, skipped, "rejection without operationEntry", with(rejection, "operationEntry", null), ADMITTED);
      expect(blue, skipped, "rejection with only its type", Map.of("type", "PrivateMandates/Rejection Entry"), ADMITTED);
      expect(blue, skipped, "rejection with an object that names nothing as document",
          with(rejection, "document", Map.of("id", "x")), ADMITTED);

      // 3b. Statement Entry and Mandate Statement type their fields (preview.9, owner decision of round 10): content
      // that does not conform is not Blue content, so an entry on T that holds it cannot be admitted and blocks T.
      var typeConflicts = new TreeMap<String, Object>();
      expect(blue, typeConflicts, "statement entry with an integer statement", with(statement, "statement", 7), TYPE);
      expect(blue, typeConflicts, "statement entry with a text statement (the base64 form of preview.8)",
          with(statement, "statement", "AAECAw=="), TYPE);
      expect(blue, typeConflicts, "statement entry with a list statement", with(statement, "statement", List.of(said)), TYPE);
      expect(blue, typeConflicts, "statement entry whose statement is another type",
          with(statement, "statement", with(said, "type", "PrivateMandates/Rejection Entry")), TYPE);
      expect(blue, typeConflicts, "statement whose verdict is a text", with(statement, "statement", with(said, "verdict", "true")), TYPE);
      expect(blue, typeConflicts, "statement whose commitment is an integer",
          with(statement, "statement", with(said, "mandateCommitment", 7)), TYPE);
      expect(blue, typeConflicts, "statement whose entry is a reference to a document",
          with(statement, "statement", with(said, "entry", operationEntry)), TYPE);
      expect(blue, typeConflicts, "statement entry with an integer signature", with(statement, "signature", 7), TYPE);
      expect(blue, typeConflicts, "statement entry whose statement is a reference to content that is not a statement",
          with(statement, "statement", document), TYPE);
      // Conformance follows the Language's type rules: a value of a type that extends Text conforms.
      expect(blue, skipped, "statement whose processor key is an Ed25519 Public Key (a Text subtype)",
          with(statement, "statement", with(said, "mandateProcessorKey", Map.of("type", "Coordination/Ed25519 Public Key",
              "value", "ef".repeat(32)))), ADMITTED);
      // Parts beside the type and the seven fields conform to the schema; the processor skips the entry.
      expect(blue, skipped, "statement with a name", with(statement, "statement", with(said, "name", "A statement")), ADMITTED);

      // 4. Naming is by BlueId, never by wire form: a reference and the same content written in full
      // give the same entry BlueId, so no rule can ask whether a field "is a reference".
      var records = map(WireData.json(Files.readString(root.resolve("blue-coordination/dist/package-records.json"))));
      String target = coordination.exportId("Signed Timeline");
      Object inline = WireData.json(map(records.get(target)).get("text").toString());
      String byReference = admitted(blue, "rejection naming by reference", with(rejection, "document", Map.of("blueId", target)));
      String byContent = admitted(blue, "rejection naming by content", with(rejection, "document", inline));
      require(byReference.equals(byContent), "A reference and its inlined content must give the same BlueId");
      require(!byReference.equals(ids.get("rejectionEntry")), "Another named document must give another entry BlueId");
      // The same for a statement: written as a reference to the statement node, admitted above, it is the node it names.
      String saidByReference = admitted(blue, "statement entry whose statement is a reference",
          with(statement, "statement", Map.of("blueId", ids.get("mandateStatement"))));
      require(saidByReference.equals(ids.get("statementEntry")), "A statement by reference and in full must give the same entry BlueId");
      require(!admitted(blue, "a changed verdict", with(said, "verdict", false)).equals(ids.get("mandateStatement")),
          "Another verdict must give another statement BlueId");

      // 5. The known limit. A {blueId} value is opened by Language admission wherever it stands in an entry,
      // as for the free document field of an Operation Request. The entry schemas cannot change that.
      var references = new TreeMap<String, Object>();
      expect(blue, references, "operation request, document content unavailable", Map.of("type", "Contracts/Operation Request",
          "channel", "c", "operation", "o", "document", unavailable), INCOMPLETE);
      expect(blue, references, "statement entry, statement is an unavailable reference",
          with(statement, "statement", unavailable), INCOMPLETE);
      expect(blue, references, "statement entry, a value of the statement is an unavailable reference",
          with(statement, "statement", with(said, "targetState", unavailable)), INCOMPLETE);
      expect(blue, references, "statement entry, unknown extra field holds an unavailable reference",
          with(statement, "note", unavailable), INCOMPLETE);
      expect(blue, references, "statement entry, unavailable reference nested in an extra field",
          with(statement, "note", Map.of("inner", List.of(unavailable))), INCOMPLETE);
      expect(blue, references, "rejection, document content unavailable", with(rejection, "document", unavailable), INCOMPLETE);
      expect(blue, references, "rejection, operationEntry content unavailable",
          with(rejection, "operationEntry", unavailable), INCOMPLETE);
      expect(blue, references, "evidence timeline entry whose rejection names unavailable content",
          Map.of("type", "Coordination/Timeline Entry", "actor", actor, "timeline", evidenceTimeline, "timestamp", 201,
              "message", with(rejection, "document", unavailable)), INCOMPLETE);
      expect(blue, references, "rejection, document blueId is not a BlueId",
          with(rejection, "document", Map.of("blueId", "not-a-blue-id")), "Invalid/InvalidBlueId");
      expect(blue, references, "rejection, document reference with other content",
          with(rejection, "document", Map.of("blueId", target, "extra", 1)), "Invalid/InvalidReferenceShape");

      // 6. Admitted as data; decided by the native rules of the specification.
      var nativeRules = new TreeMap<String, Object>();
      expect(blue, nativeRules, "mandate processor key not lower-case hex", with(channel, "mandateProcessorKey", "EF".repeat(32)), ADMITTED);
      expect(blue, nativeRules, "commitment not lower-case hex", with(authority, "mandateCommitment", "zz".repeat(32)), ADMITTED);
      expect(blue, nativeRules, "signer key not lower-case hex", with(channel, "statementSignerKey", "CD".repeat(32)), ADMITTED);
      // Key well-formedness beyond the length is a native rule: a small-order key, a non-canonical encoding
      // and bytes that are no curve point are all admitted by the schema.
      final String IDENTITY = "01" + "00".repeat(31), ORDER8 = "26e8958fc2b227b045c3f489f2ef98f0d5dfac05d3c63339b13802886d53fc05",
          Y_IS_P = "ed" + "ff".repeat(30) + "7f", NO_POINT = "02" + "00".repeat(31);
      expect(blue, nativeRules, "mandate processor key of small order (identity)", with(channel, "mandateProcessorKey", IDENTITY), ADMITTED);
      expect(blue, nativeRules, "mandate processor key of small order (order 8)", with(channel, "mandateProcessorKey", ORDER8), ADMITTED);
      expect(blue, nativeRules, "mandate processor key not canonically encoded (y = p)", with(channel, "mandateProcessorKey", Y_IS_P), ADMITTED);
      expect(blue, nativeRules, "mandate processor key that is no curve point (y = 2)", with(channel, "mandateProcessorKey", NO_POINT), ADMITTED);
      // Typing of evidenceTimeline is structural; "by ancestry a Signed Timeline" is a native rule.
      expect(blue, nativeRules, "channel whose evidence timeline is typed as a plain Timeline",
          with(channel, "evidenceTimeline", with(evidenceTimeline, "type", "Coordination/Timeline")), ADMITTED);
      // Id forms inside a statement are native rules: an id that is not canonical base58 is a text like any other.
      expect(blue, nativeRules, "statement whose channel type is not an id",
          with(statement, "statement", with(said, "channelType", "not-a-blue-id")), ADMITTED);
      expect(blue, nativeRules, "signer key of small order", with(channel, "statementSignerKey", IDENTITY), ADMITTED);
      expect(blue, nativeRules, "signer key that is no curve point (y = 2)", with(channel, "statementSignerKey", NO_POINT), ADMITTED);

      // 7. Mandate State Attestation: the document the mandate processor signs (its BlueId is signed).
      var attestationCases = new TreeMap<String, Object>();
      // The referenced documents are written in full here: this tool holds no mandate, and a reference and
      // its content written in full are the same Blue content (case 5). ref1 and ref2 stand for a timeline
      // and an entry.
      Map<String, Object> ref1 = timeline;
      Map<String, Object> ref2 = with(operationTimelineEntry, "onBehalfOf", null);
      Map<String, Object> attestation = new TreeMap<>(Map.of("type", "PrivateMandates/Mandate State Attestation",
          "mandate", actor, "state", provider,
          "authorityPackage", mandates.blueId(),
          "position", List.of(Map.of("timeline", ref1), Map.of("timeline", ref2, "lastEntry", ref2)),
          "sequence", 0));
      ids.put("attestation", admitted(blue, "attestation", attestation));
      expect(blue, attestationCases, "well-formed attestation whose references resolve", attestation, ADMITTED);
      expect(blue, attestationCases, "with documents, a later sequence and previous", with(with(with(attestation,
          "documents", List.of(ref1)), "sequence", 3), "previous", ref2), ADMITTED);
      Map<String, Object> firing = Map.of("timestamp", 900, "source", "1".repeat(32), "entry", "z".repeat(43));
      // A reference to a type definition resolves but is not a value, so it does not satisfy a required field.
      expect(blue, attestationCases, "mandate that is a reference to a type definition",
          with(attestation, "mandate", Map.of("blueId", mandates.exportId("Mandate"))), SCHEMA);
      // The two timer bounds name a firing by its order key: timestamp, Timer Source id, Timer Entry id.
      expect(blue, attestationCases, "with a next timer bound", with(attestation, "nextTimerFiring", firing), ADMITTED);
      expect(blue, attestationCases, "with both timer bounds", with(with(attestation, "nextTimerFiring", firing),
          "lastTimerFiring", with(firing, "timestamp", 100)), ADMITTED);
      for (String part : List.of("timestamp", "source", "entry"))
        expect(blue, attestationCases, "timer bound without " + part, with(attestation, "nextTimerFiring", with(firing, part, null)), SCHEMA);
      expect(blue, attestationCases, "timer bound with a negative timestamp",
          with(attestation, "nextTimerFiring", with(firing, "timestamp", -1)), SCHEMA);
      expect(blue, attestationCases, "timer bound with a short source id",
          with(attestation, "nextTimerFiring", with(firing, "source", "abc")), SCHEMA);
      expect(blue, attestationCases, "timer bound with an entry id of 45 characters",
          with(attestation, "nextTimerFiring", with(firing, "entry", "z".repeat(45))), SCHEMA);
      expect(blue, attestationCases, "timer bound whose timestamp is a text",
          with(attestation, "nextTimerFiring", with(firing, "timestamp", "soon")), TYPE);
      expect(blue, attestationCases, "timer bound that is a text", with(attestation, "nextTimerFiring", "soon"), TYPE);
      for (String field : List.of("mandate", "state", "authorityPackage", "position", "sequence"))
        expect(blue, attestationCases, "without " + field, with(attestation, field, null), SCHEMA);
      expect(blue, attestationCases, "negative sequence", with(attestation, "sequence", -1), SCHEMA);
      expect(blue, attestationCases, "sequence that is not a number", with(attestation, "sequence", "first"), TYPE);
      // A BlueId is the base58 text of 32 bytes: 32 to 44 characters.
      expect(blue, attestationCases, "authorityPackage of 42 characters",
          with(attestation, "authorityPackage", "1tVm6cThRU3drxZ9G9xTDz3kpTJep4CpNQxUj9CFwL"), ADMITTED);
      expect(blue, attestationCases, "authorityPackage of 32 characters", with(attestation, "authorityPackage", "1".repeat(32)), ADMITTED);
      expect(blue, attestationCases, "authorityPackage of 45 characters", with(attestation, "authorityPackage", "z".repeat(45)), SCHEMA);
      expect(blue, attestationCases, "authorityPackage of 31 characters", with(attestation, "authorityPackage", "1".repeat(31)), SCHEMA);
      expect(blue, attestationCases, "empty position", with(attestation, "position", List.of()), SCHEMA);
      expect(blue, attestationCases, "position that is not a list", with(attestation, "position", "x"), TYPE);
      // A reference may name a member of a cyclic set: a plain id, '#' and a canonical decimal index. The
      // Language accepts that form and refuses the others; the content of the made-up ids is not held here.
      var memberIds = new TreeMap<String, Object>();
      for (String index : List.of("0", "3", "10", "999999999"))
        expect(blue, memberIds, "state named by a member id #" + index,
            with(attestation, "state", Map.of("blueId", UNHELD + "#" + index)), INCOMPLETE);
      expect(blue, memberIds, "mandate named by a member id", with(attestation, "mandate", Map.of("blueId", UNHELD + "#1")), INCOMPLETE);
      expect(blue, memberIds, "documents naming a member id",
          with(attestation, "documents", List.of(Map.of("blueId", UNHELD + "#0"))), INCOMPLETE);
      expect(blue, memberIds, "last entry named by a member id", with(attestation, "position",
          List.of(Map.of("timeline", ref1, "lastEntry", Map.of("blueId", UNHELD + "#2")))), INCOMPLETE);
      for (String bad : List.of("#01", "#-1", "#+1", "#", "#1#2", "#1a", "# 1", "#１"))
        expect(blue, memberIds, "state named by an id ending in " + bad,
            with(attestation, "state", Map.of("blueId", UNHELD + bad)), "Invalid/InvalidBlueId");
      expect(blue, memberIds, "state named by a member id whose master is not a plain id",
          with(attestation, "state", Map.of("blueId", "not-a-blue-id#0")), "Invalid/InvalidBlueId");
      // Left to the signer: the bound of 9 digits on the index, and plain-only positions.
      expect(blue, memberIds, "state named by a member id with an index of 10 digits (signer rule)",
          with(attestation, "state", Map.of("blueId", UNHELD + "#1234567890")), INCOMPLETE);
      expect(blue, memberIds, "previous named by a member id (signer rule: plain only)",
          with(attestation, "previous", Map.of("blueId", UNHELD + "#0")), INCOMPLETE);

      // The schema does not close the field set or check the canonical construction: left to the verifier.
      var attestationVerifier = new TreeMap<String, Object>();
      expect(blue, attestationVerifier, "extra field with a value", with(attestation, "signature", HEX), ADMITTED);
      expect(blue, attestationVerifier, "extra field carrying only a type", with(attestation, "note", Map.of("type", "Text")), ADMITTED);
      expect(blue, attestationVerifier, "sequence written as the text \"0\"", with(attestation, "sequence", "0"), ADMITTED);
      expect(blue, attestationVerifier, "previous present with sequence 0", with(attestation, "previous", ref2), ADMITTED);
      expect(blue, attestationVerifier, "later sequence without previous", with(attestation, "sequence", 3), ADMITTED);
      expect(blue, attestationVerifier, "position rows not ascending",
          with(attestation, "position", List.of(Map.of("timeline", ref2), Map.of("timeline", ref1))), ADMITTED);
      expect(blue, attestationVerifier, "position row with another field",
          with(attestation, "position", List.of(Map.of("timeline", ref1, "note", "x"))), ADMITTED);
      expect(blue, attestationVerifier, "timer bound with a further part",
          with(attestation, "nextTimerFiring", with(firing, "note", "x")), ADMITTED);
      expect(blue, attestationVerifier, "timer source id with a character outside base58",
          with(attestation, "nextTimerFiring", with(firing, "source", "0".repeat(32))), ADMITTED);
      expect(blue, attestationVerifier, "mandate that is a text, not a reference", with(attestation, "mandate", "x"), ADMITTED);

      require(MISMATCHES.isEmpty(), "Language behaviour differs from the recorded expectation:\n" + String.join("\n", MISMATCHES));

      var result = new TreeMap<String, Object>();
      result.put("coordinationPackage", coordination.blueId());
      result.put("mandatesPackage", mandates.blueId());
      result.put("privateMandatesPackage", privateMandates.blueId());
      var typeIds = new TreeMap<String, Object>();
      for (String name : List.of("Timeline Channel", "Signed Timeline", "Timeline Entry"))
        typeIds.put("Coordination/" + name, coordination.exportId(name));
      for (String name : privateMandates.exports().keySet()) typeIds.put("PrivateMandates/" + name, privateMandates.exportId(name));
      result.put("typeBlueIds", typeIds);
      result.put("sampleBlueIds", ids);
      result.put("schemaDecisions", schema);
      result.put("authorityAdmittedBySchemaRejectedByProcessorRule", authorityNative);
      result.put("entriesAdmittedBySchemaSkippedByProcessor", skipped);
      result.put("statementTypeConflictsInadmissible", typeConflicts);
      result.put("referenceAndInlinedContentSameBlueId", byReference.equals(byContent));
      result.put("referenceAdmissionOutcomes", references);
      result.put("leftToNativeRules", nativeRules);
      result.put("attestationSchemaDecisions", attestationCases);
      result.put("memberIdReferenceOutcomes", memberIds);
      result.put("attestationAdmittedBySchemaLeftToVerifier", attestationVerifier);
      result.put("statementTestVector", statementVector(blue, privateMandates));
      result.put("scope", "Language schema, inheritance and unchanged default-edition identities; not native execution qualification");
      System.out.println(WireData.write(result));
    }
  }
}
