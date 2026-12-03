package blue.core;

import blue.contracts.Contracts;
import blue.language.next.Exact;
import blue.language.next.NativeRuntime;
import blue.language.next.WireData;
import blue.packages.QualificationRuntime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Takes the canonical preparation path before the native fixture submits an operation. */
public final class CollectionInputPreparation {
  private CollectionInputPreparation() {}

  public static Object event(CompositionPackages packages, Contracts processor, Contracts.Document document,
      String actor, String operation, Object request) {
    var exact = new Exact.Ref(document.blueId());
    var execution = processor.execution();
    var slot = execution.values().select(exact, "/contracts/" + operation);
    var declaration = execution.declaration(execution.values().exact(slot));
    if (!actor.equals(declaration.get("channel"))) {
      throw new AssertionError(operation + " is not declared for " + actor);
    }
    var input = Map.<String, Object>of("requestJson", WireData.write(wireValue(packages, request)));
    var preparation = OperationPreparation.evaluate(execution, declaration, exact, operation,
        Map.of("channel", actor), input, QualificationRuntime.bindings());
    var validation = CompositionPackages.obj(preparation.get("validation"));
    if (!"valid".equals(validation.get("status"))) {
      throw new AssertionError(operation + " preparation " + WireData.write(validation));
    }
    return Map.of("source", actor, "operation", WireData.json((String) preparation.get("messageJson")));
  }

  private static Object wireValue(CompositionPackages packages, Object value) {
    if (value instanceof List<?> list) {
      return list.stream().map(item -> wireValue(packages, item)).toList();
    }
    if (!(value instanceof Map<?, ?> object)) return value;
    var exact = new LinkedHashMap<String, Object>();
    for (var entry : object.entrySet()) {
      String key = (String) entry.getKey();
      Object child = entry.getValue();
      if ((key.equals("type") || key.equals("itemType")) && child instanceof String alias) {
        child = NativeRuntime.CORE.containsKey(alias)
            ? Map.of("blueId", NativeRuntime.CORE.get(alias))
            : packages.input(alias, Map.of()).get("type");
      } else {
        child = wireValue(packages, child);
      }
      exact.put(key, child);
    }
    return exact;
  }
}
