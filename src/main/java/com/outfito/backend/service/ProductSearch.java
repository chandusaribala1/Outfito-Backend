package com.outfito.backend.service;

import com.outfito.backend.entity.Product;
import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Stream;
import java.util.regex.Pattern;

/** Parse once per request. Required terms are conjunctive, aliases within a type are alternatives. */
public final class ProductSearch {
  private static final Map<String, List<String>> DEPARTMENTS = Map.of(
      "appliances", List.of("appliances", "washing machines", "refrigerators"),
      "home decor", List.of("home decor", "door decor"),
      "kitchen", List.of("kitchen", "kitchen decor", "cooking accessories"));

  static List<String> departments(String key) {
    return DEPARTMENTS.getOrDefault(key, List.of(key));
  }

  static final List<String> APPLIANCE_TYPES = List.of(
      "air conditioner", "air cooler", "electric kettle", "induction cooktop", "microwave oven",
      "mixer grinder", "robot vacuum", "tower fan", "vacuum cleaner");

  private static final Map<String, String> AUDIENCE = new HashMap<>();
  private static final Map<String, String> TYPES = new LinkedHashMap<>();
  private static final Map<String, String> FIXES = Map.of(
      "phant", "pant", "pents", "pants", "shert", "shirt", "jens", "jeans", "dres", "dress");
  static {
    group(AUDIENCE, "men man male gents mens");
    group(AUDIENCE, "women woman female ladies womens");
    group(AUDIENCE, "kids kid child children");
    group(AUDIENCE, "boys boy");
    group(AUDIENCE, "girls girl");
    group(TYPES, "mobile mobiles phone phones smartphone smartphones");
    group(TYPES, "laptop laptops notebook notebooks");
    group(TYPES, "cover covers case cases");
    group(TYPES, "bag bags backpack backpacks");
    group(TYPES, "fridge fridges refrigerator refrigerators");
    group(TYPES, "washer washers");
    group(TYPES, "machine machines");
    group(TYPES, "bed beds");
    group(TYPES, "wood wooden oak teak walnut pine timber");
    group(TYPES, "pants pant trousers trouser jeans jean joggers jogger chinos chino");
    group(TYPES, "tops top blouses blouse");
    group(TYPES, "shoes shoe footwear sneakers sneaker sandals sandal boots boot");
    group(TYPES, "shirts shirt");
    group(TYPES, "tshirts tshirt tees tee");
    group(TYPES, "dresses dress");
    group(TYPES, "toys toy");
    group(TYPES, "accessories accessory");
    group(TYPES, "jackets jacket");
    group(TYPES, "handbags handbag");
    group(TYPES, "kurtis kurti");
    group(TYPES, "sarees saree");
  }

  private static void group(Map<String, String> index, String words) {
    var tokens = words.split(" ");
    for (String token : tokens) index.put(token, tokens[0]);
  }

  private static final Pattern POSSESSIVE = Pattern.compile("['\u2019]s\\b");
  private static final Pattern T_SHIRT = Pattern.compile("\\bt[ -]shirts?\\b");
  private static final Pattern SEPARATOR = Pattern.compile("[^\\p{L}\\p{N}]+");

  private static String normalize(String text) {
    String lower = Objects.toString(text, "").toLowerCase(Locale.ROOT);
    String plain = POSSESSIVE.matcher(lower).replaceAll("");
    String joined = T_SHIRT.matcher(plain).replaceAll("tshirt");
    return SEPARATOR.matcher(joined).replaceAll(" ").strip();
  }

  private static List<String> words(String text) {
    return Arrays.asList(normalize(text).split(" "));
  }

  private final List<String> audience = new ArrayList<>();
  private final List<String> terms = new ArrayList<>();
  private final String query;
  private final String raw;
  private final boolean pairing;
  private final String department;
  private boolean fuzzy;
  private String size;
  private BigDecimal ceiling;

  public ProductSearch(String input) {
    raw = Objects.toString(input, "").strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    var tokens = new ArrayList<>(words(raw));
    for (int i = 0; i < tokens.size(); i++) {
      String token = tokens.get(i);
      if (FIXES.containsKey(token)) {
        tokens.set(i, FIXES.get(token));
        fuzzy = true;
      }
    }
    query = String.join(" ", tokens);
    for (int i = 0; i < tokens.size(); i++) {
      String word = tokens.get(i);
      if (word.isEmpty() || word.equals("for")) continue;
      if (AUDIENCE.containsKey(word)) audience.add(AUDIENCE.get(word));
      else if (word.equals("size") && i + 1 < tokens.size()) size = tokens.get(++i);
      else if (word.equals("under") && i + 1 < tokens.size() && tokens.get(i + 1).matches("[0-9]+"))
        ceiling = new BigDecimal(tokens.get(++i));
      else terms.add(word);
    }
    // A device by itself means the device, while "laptop bag" targets accessories.
    department = switch (query) {
      case "phones", "phone", "mobile", "mobiles", "smartphone", "smartphones" -> "mobiles";
      case "laptop", "laptops" -> "laptops";
      case "kitchen items", "kitchen products", "kitchen" -> "kitchen";
      case "washer", "washers", "washing machine", "washing machines" -> "washing machines";
      case "fridge", "fridges", "refrigerator", "refrigerators" -> "refrigerators";
      case "appliances", "home decor", "door decor", "kitchen decor", "cooking accessories",
           "electronics", "mobile accessories", "laptop accessories", "furniture", "cleaning",
           "bedding" -> query;
      default -> "";
    };
    pairing = terms.contains("jeans") && terms.stream().anyMatch(w -> "tops".equals(TYPES.get(w)));
    if (pairing) terms.remove("jeans");
  }

  public List<String> suggestions() {
    if (query.isBlank()) return List.of();
    var result = new LinkedHashSet<String>();
    if (fuzzy) result.add(query);
    int start = query.lastIndexOf(' ')+1;
    Stream.concat(TYPES.keySet().stream(), Stream.of("men", "women", "boys", "girls", "kids"))
        .filter(w -> w.startsWith(query.substring(start)))
        .map(w -> query.substring(0, start)+w).filter(w -> !w.equals(query))
        .limit(5).forEach(result::add);
    return List.copyOf(result);
  }

  private record Match(Product product, int rank) {}

  List<Product> ranked(List<Product> source, boolean inventory) {
    if (raw.isEmpty()) return source;
    return source.stream().map(p -> new Match(p, rank(p, inventory)))
        .filter(m -> m.rank >= 0).sorted(Comparator.comparingInt(Match::rank))
        .map(Match::product).toList();
  }

  private int rank(Product p, boolean inventory) {
    if (size != null && p.getSizes().stream().noneMatch(size::equalsIgnoreCase)) return -1;
    if (ceiling != null && p.getSalePrice().compareTo(ceiling) >= 0) return -1;
    if (!department.isEmpty()) {
      String categoryName = normalize(p.getCategory());
      boolean appliance = department.equals("appliances")
          && Set.of("electronics", "cleaning").contains(categoryName)
          && APPLIANCE_TYPES.contains(normalize(p.getSubcategory()));
      if (!appliance && !departments(department).contains(categoryName)) return -1;
      return categoryName.equals(query) ? 0 : 4;
    }
    var name = words(p.getName());
    var sub = words(p.getSubcategory());
    var category = words(p.getCategory());
    var identity = new HashSet<>(category);
    identity.addAll(sub);
    identity.addAll(name);
    if (identity.contains("toy") || identity.contains("toys")) {
      if (category.contains("toys") || words(p.getDescription()).stream().anyMatch(w -> "kids".equals(AUDIENCE.get(w)))) {
        identity.add("kids");
      }
    }
    var groups = new HashSet<String>();
    for (var word : identity) if (AUDIENCE.containsKey(word)) groups.add(AUDIENCE.get(word));
    if (groups.contains("boys") || groups.contains("girls")) groups.add("kids");
    for (var group : audience) {
      if (!groups.contains(group)) return -1;
      if ((group.equals("boys") || group.equals("girls"))
          && category.stream().anyMatch(w -> Set.of("men", "women").contains(w))) return -1;
      if (Set.of("men", "women", "kids").contains(group)
          && category.stream().map(AUDIENCE::get).filter(Objects::nonNull)
              .anyMatch(g -> !g.equals(group) && !(group.equals("kids") && Set.of("boys", "girls").contains(g))))
        return -1;
    }
    if (inventory && terms.stream().noneMatch(TYPES::containsKey) && audience.isEmpty() && p.getId().toLowerCase(Locale.ROOT).contains(raw)) return 0;
    if (query.isEmpty() || (terms.isEmpty() && audience.isEmpty() && size == null && ceiling == null)) return -1;
    var details = words(p.getDescription());
    // Only treat ambiguous words as clothing within apparel departments.
    if (query.equals(String.join(" ", name)) && !fuzzy) return 0;
    if (terms.stream().map(TYPES::get).filter(Objects::nonNull)
        .anyMatch(type -> Set.of("tops", "shirts", "tshirts", "pants", "dresses", "shoes").contains(type))
        && Collections.disjoint(category, Set.of("men", "women", "kids", "footwear", "clothing", "fashion", "apparel")))
      return -1;
    if (pairing && sub.stream().anyMatch(w -> "pants".equals(TYPES.get(w)))) return -1;
    var attributes = new HashSet<>(words(p.getBrand()));
    if (inventory) {
      if (p.getVendor() != null) attributes.addAll(words(p.getVendor().getFullName()));
      attributes.addAll(words(p.getStockQuantity() <= 0 ? "out of stock" :
          p.getStockQuantity() <= 5 ? "few items left low stock in stock" : "in stock"));
    }
    int rank = 0;
    for (String term : terms) {
      String type = TYPES.get(term);
      int score;
      if (type != null) {
        String root = singular(term);
        boolean direct = identity.stream().anyMatch(w -> singular(w).equals(root));
        if (!direct) {
          boolean broad = Set.of("pant", "top", "shoe", "footwear", "accessory").contains(root)
              || Set.of("mobile", "laptop", "cover", "bag", "fridge", "wood").contains(type);
          if (type.equals("wood") && details.stream().anyMatch(w -> type.equals(TYPES.get(w)))) {
            rank = 6;
            continue;
          }
          if (!broad || identity.stream().noneMatch(w -> type.equals(TYPES.get(w)))) return -1;
          score = 4;
        } else if (!audience.isEmpty()) {
          score = 1;
        } else {
          score = name.stream().anyMatch(w -> singular(w).equals(root)) ? 2 : 3;
        }
      } else if (name.contains(term) || attributes.contains(term)) score = 2;
      else if (sub.contains(term) || category.contains(term)) score = 3;
      else if (term.length() >= 4 && !Set.of("black", "white", "blue", "green", "pink", "brown", "grey", "gray", "yellow", "orange", "purple").contains(term) && identity.stream().anyMatch(w -> editDistanceAtMostOne(w, term))) score = 5;
      else if (details.contains(term)) score = 6;
      else return -1;
      rank = Math.max(rank, score);
    }
    if (query.equals(String.join(" ", category))) return 0;
    if (pairing && (details.contains("jeans") || details.contains("denim") || name.contains("jeans"))) return 1;
    return fuzzy ? Math.max(5, rank) * 10 + rank : rank * 10;
  }

  private static String singular(String word) {
    if (word.equals("dresses")) return "dress";
    if (word.equals("accessories")) return "accessory";
    return word.endsWith("s") && !word.endsWith("ss") ? word.substring(0, word.length()-1) : word;
  }

  private static boolean editDistanceAtMostOne(String left, String right) {
    int i = 0, j = 0, edits = 0;
    while (i < left.length() && j < right.length()) {
      if (left.charAt(i) == right.charAt(j)) { i++; j++; continue; }
      if (++edits > 1) return false;
      if (left.length() > right.length()) i++;
      else if (right.length() > left.length()) j++;
      else { i++; j++; }
    }
    return edits + left.length() - i + right.length() - j <= 1;
  }

}
