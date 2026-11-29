import blue.coordination.AuthoringRuntime;
import blue.core.CompositionPackages;
import blue.language.next.WireData;
import blue.packages.QualificationRuntime;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

/** Exercises sparse signing of a maximum-size timed catalogue through the Commerce validator. */
public final class ActivationCatalogCapacityConformance {
  private static final String CATALOG = "/terms/catalog";
  private static final String DISCOUNT = "/entries/item-0/guestDiscountPercent";
  private static final long GAS_LIMIT = 10_000_000;

  static Map<String, Object> m(Object... pairs) { return ActivationCollectionConformance.m(pairs); }
  static Map<String, Object> obj(Object value) { return CompositionPackages.obj(value); }
  static void require(boolean value, String message) { ActivationCollectionConformance.require(value, message); }

  static String boundedText(String prefix, int length) {
    return prefix + "菜".repeat(length - prefix.length());
  }

  public static void main(String[] args) throws Exception {
    var root = Path.of(args[0]);
    var catalogue = root.resolve(args.length > 1 ? args[1] : "PACKAGES.json");
    var packages = CompositionPackages.published(root, catalogue);
    Object validator = WireData.parse("""
        args:
          candidate: {}
          current: {}
          role: {type: Text}
        expr:
          $call:
            function: validateCatalogReplacement
            args:
              current: {$var: {name: current, path: /terms/catalog}}
              replacement: {$var: {name: candidate, path: /terms/catalog}}
        """, "yaml");
    var source = ActivationCollectionConformance.source(250, validator, List.of(CATALOG), m(CATALOG, "object"));
    var entries = m();
    var durations = IntStream.rangeClosed(145, 168).boxed().toList();
    for (int index = 0; index < 250; index++) {
      entries.put("item-" + index,
          m("label", boundedText("Item " + index + " ", 120),
              "description", boundedText("Details for item " + index + " ", 2000),
              "pricingUnit", "per_selected_hour", "dateRequired", true, "unitAmountMinor", 1900 + index,
              "dateSelectionHint", boundedText("Date hint for item " + index + " ", 500),
              "allowedDurationHours", durations,
              "guestDiscountPercent", 5, "maxQuantity", 1000));
    }
    obj(source.get("terms")).put("catalog", m("currency", "USD", "supplierId", "seller", "revision", 1, "entries", entries));
    var activation = obj(obj(source.get("clauses")).get("activation"));
    obj(obj(activation.get("parameters")).get("negotiation"))
        .put("collectionValidatorLibrary", m("type", "Commerce/Catalog Functions"));

    try (var runtime = new AuthoringRuntime(QualificationRuntime.bindings())) {
      var processor = runtime.processor(packages.language());
      require(processor.gasPolicy().sharedLimit() == GAS_LIMIT, "Use the published Contracts gas budget");
      var initialized = processor.initialize(source);
      require(initialized.status().equals("APPLIED"), "Catalogue initialization: " + initialized.observations());
      var document = initialized.document();
      var base = processor.read(document, "/activation/terms/ref");
      var change = ActivationCollectionConformance.edit(CATALOG,
          ActivationCollectionConformance.patch("replace", "/revision", 2),
          ActivationCollectionConformance.patch("replace", DISCOUNT, 7));
      var request = ActivationCollectionConformance.proposal(base, "discount-seven", null, change);
      int requestBytes = WireData.write(request).getBytes(StandardCharsets.UTF_8).length;
      require(requestBytes < 32 * 1024, "Sparse request must fit the operation preparation transport");
      var proposed = processor.process(document, OperationCatalogConformance.event(document, "seller",
          "proposeAndActivate_seller", request), 1);
      require(proposed.status().equals("APPLIED"), "Combined proposal and signature: " + proposed.observations());
      document = proposed.document();
      var terms = processor.read(document, "/activation/negotiation/proposal/termsRef");
      require("5".equals(processor.read(document, CATALOG + DISCOUNT).toString()), "One vote keeps current terms");
      var approved = processor.process(document, OperationCatalogConformance.event(document, "partner", "activate_partner",
          ActivationCollectionConformance.select("discount-seven", terms)), 2);
      require(approved.status().equals("APPLIED"), "Second signature: " + approved.observations());
      require(Boolean.TRUE.equals(processor.read(approved.document(), "/activation/active")), "Both votes activate the catalogue");
      require("7".equals(processor.read(approved.document(), CATALOG + DISCOUNT).toString()), "Selected discount becomes effective");
      require("5".equals(processor.read(approved.document(), CATALOG + "/entries/item-249/guestDiscountPercent").toString()),
          "Unchanged product keeps its discount");
      System.out.printf("PASS 250 timed products with 2,000-character descriptions and 24 durations. wireBytes=%d initializationGas=%d proposalGas=%d secondSignatureGas=%d%n",
          requestBytes, initialized.gas(), proposed.gas(), approved.gas());
    }
  }
}
