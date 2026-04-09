import java.util.*;

enum PricePreference {
    CHEAP, STANDARD, EXPENSIVE
}

class Product {
    String id;
    String name;
    String category;
    double price;
    double rating;
    int stock;
    LinkedList<Customer> customersWhoPurchased;
    LinkedList<String> stockHistory; // For stock arrivals

    public Product(String id, String name, String category, double price, double rating, int stock) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.price = price;
        this.rating = rating;
        this.stock = stock;
        this.customersWhoPurchased = new LinkedList<>();
        this.stockHistory = new LinkedList<>();
    }

    @Override
    public String toString() {
        return "Product{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", category='" + category + '\'' +
                ", price=" + price +
                ", rating=" + rating +
                ", stock=" + stock +
                '}';
    }
}

class Customer {
    String id;
    String name;
    PricePreference preference;
    LinkedList<Product> purchasedItems;
    LinkedList<Product> favoriteItems;
    Stack<String> recentActions; // For undo, e.g., "added product X"

    public Customer(String id, String name, PricePreference preference) {
        this.id = id;
        this.name = name;
        this.preference = preference;
        this.purchasedItems = new LinkedList<>();
        this.favoriteItems = new LinkedList<>();
        this.recentActions = new Stack<>();
    }

    @Override
    public String toString() {
        return "Customer{" +
                "id='" + id + '\'' +
                ", name='" + name + '\'' +
                ", preference=" + preference +
                '}';
    }
}

class CategoryNode {
    String name;
    List<CategoryNode> subCategories;
    List<Product> products;

    public CategoryNode(String name) {
        this.name = name;
        this.subCategories = new ArrayList<>();
        this.products = new ArrayList<>();
    }
}

class PopularityComparator implements Comparator<Product> {
    @Override
    public int compare(Product p1, Product p2) {
        // Higher rating and more purchases = higher popularity
        double score1 = p1.rating * p1.customersWhoPurchased.size();
        double score2 = p2.rating * p2.customersWhoPurchased.size();
        return Double.compare(score2, score1); // Max heap
    }
}

class PriceComparator implements Comparator<Product> {
    @Override
    public int compare(Product p1, Product p2) {
        return Double.compare(p1.price, p2.price); // Min heap for cheapest
    }
}

class StockComparator implements Comparator<Product> {
    @Override
    public int compare(Product p1, Product p2) {
        return Integer.compare(p1.stock, p2.stock); // Min heap for low stock
    }
}

class SupplierGraph {
    Map<String, List<String>> adjList; // Supplier locations as nodes

    public SupplierGraph() {
        this.adjList = new HashMap<>();
    }

    public void addEdge(String u, String v) {
        adjList.computeIfAbsent(u, k -> new ArrayList<>()).add(v);
        adjList.computeIfAbsent(v, k -> new ArrayList<>()).add(u); // Undirected
    }

    // BFS for shortest path (simplified, assuming unit weights)
    public List<String> shortestPath(String start, String end) {
        Map<String, String> parent = new HashMap<>();
        Queue<String> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();
        queue.add(start);
        visited.add(start);
        parent.put(start, null);

        while (!queue.isEmpty()) {
            String current = queue.poll();
            if (current.equals(end)) break;
            for (String neighbor : adjList.getOrDefault(current, new ArrayList<>())) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    queue.add(neighbor);
                    parent.put(neighbor, current);
                }
            }
        }

        List<String> path = new ArrayList<>();
        for (String at = end; at != null; at = parent.get(at)) {
            path.add(at);
        }
        Collections.reverse(path);
        return path;
    }
}

public class SuperMarket {
    private Map<String, Product> productHashTable; // Hash Table for products
    private Map<String, Customer> customerMap; // For customers
    private CategoryNode rootCategory; // Root of category tree
    private PriorityQueue<Product> popularityHeap; // Max heap for popularity
    private PriorityQueue<Product> priceHeap; // Min heap for price
    private PriorityQueue<Product> lowStockHeap; // Min heap for low stock
    private Queue<Customer> billingQueue; // Queue for checkout
    private SupplierGraph supplierGraph; // Graph for suppliers

    public SuperMarket() {
        this.productHashTable = new HashMap<>();
        this.customerMap = new HashMap<>();
        this.rootCategory = new CategoryNode("Root");
        this.popularityHeap = new PriorityQueue<>(new PopularityComparator());
        this.priceHeap = new PriorityQueue<>(new PriceComparator());
        this.lowStockHeap = new PriorityQueue<>(new StockComparator());
        this.billingQueue = new LinkedList<>();
        this.supplierGraph = new SupplierGraph();
    }

    // Add Product
    public void addProduct(String id, String name, String category, double price, double rating, int stock) {
        Product product = new Product(id, name, category, price, rating, stock);
        productHashTable.put(id, product);
        addToCategoryTree(category, product);
        popularityHeap.add(product);
        priceHeap.add(product);
        lowStockHeap.add(product);
    }

    // Remove Product
    public void removeProduct(String id) {
        Product product = productHashTable.remove(id);
        if (product != null) {
            // Remove from heaps (heaps don't support direct removal easily, so rebuild or use a set)
            // For simplicity, we'll skip heap removal in this implementation
            removeFromCategoryTree(product.category, product);
        }
    }

    // Add to Category Tree
    private void addToCategoryTree(String categoryPath, Product product) {
        String[] categories = categoryPath.split(" → ");
        CategoryNode current = rootCategory;
        for (String cat : categories) {
            CategoryNode child = null;
            for (CategoryNode sub : current.subCategories) {
                if (sub.name.equals(cat)) {
                    child = sub;
                    break;
                }
            }
            if (child == null) {
                child = new CategoryNode(cat);
                current.subCategories.add(child);
            }
            current = child;
        }
        current.products.add(product);
    }

    // Remove from Category Tree (simplified)
    private void removeFromCategoryTree(String categoryPath, Product product) {
        // Implementation omitted for brevity
    }

    // Add Customer
    public void addCustomer(String id, String name, PricePreference preference) {
        Customer customer = new Customer(id, name, preference);
        customerMap.put(id, customer);
    }

    // Add Item to Cart
    public void addToCart(String customerId, String productId) {
        Customer customer = customerMap.get(customerId);
        Product product = productHashTable.get(productId);
        if (customer != null && product != null && product.stock > 0) {
            customer.purchasedItems.add(product);
            product.customersWhoPurchased.add(customer);
            customer.recentActions.push("Added " + product.name);
            product.stock--; // Decrease stock
            lowStockHeap.remove(product); // Re-add to heap
            lowStockHeap.add(product);
        }
    }

    // Undo Last Action
    public void undo(String customerId) {
        Customer customer = customerMap.get(customerId);
        if (customer != null && !customer.recentActions.isEmpty()) {
            String action = customer.recentActions.pop();
            // Parse action and undo (simplified)
            System.out.println("Undid: " + action);
        }
    }

    // Checkout
    public void checkout(String customerId) {
        Customer customer = customerMap.get(customerId);
        if (customer != null) {
            billingQueue.add(customer);
            // Process billing (simplified)
            System.out.println("Customer " + customer.name + " added to billing queue.");
        }
    }

    // Recommend Best Product
    public Product recommendBestProduct(String category, PricePreference preference) {
        // Filter products in category
        List<Product> candidates = getProductsInCategory(category);
        if (candidates.isEmpty()) return null;

        // Use heaps to find best
        Product best = null;
        double bestScore = Double.MIN_VALUE;
        for (Product p : candidates) {
            double score = calculateScore(p, preference);
            if (score > bestScore) {
                bestScore = score;
                best = p;
            }
        }
        return best;
    }

    private List<Product> getProductsInCategory(String categoryPath) {
        String[] categories = categoryPath.split(" → ");
        CategoryNode current = rootCategory;
        for (String cat : categories) {
            boolean found = false;
            for (CategoryNode sub : current.subCategories) {
                if (sub.name.equals(cat)) {
                    current = sub;
                    found = true;
                    break;
                }
            }
            if (!found) return new ArrayList<>();
        }
        return current.products;
    }

    private double calculateScore(Product p, PricePreference pref) {
        double priceScore = 0;
        if (pref == PricePreference.CHEAP) {
            priceScore = 1 / (p.price + 1); // Lower price higher score
        } else if (pref == PricePreference.EXPENSIVE) {
            priceScore = p.price;
        } else {
            priceScore = 1; // Neutral
        }
        double popularityScore = p.rating * p.customersWhoPurchased.size();
        return priceScore + popularityScore;
    }

    // Restock Alert
    public List<Product> getLowStockAlerts(int threshold) {
        List<Product> alerts = new ArrayList<>();
        for (Product p : lowStockHeap) {
            if (p.stock < threshold) {
                alerts.add(p);
            } else {
                break; // Since min heap, can stop
            }
        }
        return alerts;
    }

    // Supplier Routing
    public void addSupplierRoute(String u, String v) {
        supplierGraph.addEdge(u, v);
    }

    public List<String> getSupplierRoute(String start, String end) {
        return supplierGraph.shortestPath(start, end);
    }

    // Menu-driven interface
    public static void main(String[] args) {
        SuperMarket system = new SuperMarket();
        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println("\nASMRS Menu:");
            System.out.println("1. Add Product");
            System.out.println("2. Remove Product");
            System.out.println("3. Add Customer");
            System.out.println("4. Add to Cart");
            System.out.println("5. Undo");
            System.out.println("6. Checkout");
            System.out.println("7. Recommend Product");
            System.out.println("8. Low Stock Alerts");
            System.out.println("9. Add Supplier Route");
            System.out.println("10. Get Supplier Route");
            System.out.println("11. Exit");
            System.out.print("Choose option: ");
            int choice = scanner.nextInt();
            scanner.nextLine(); // Consume newline

            switch (choice) {
                case 1:
                    System.out.print("Product ID: ");
                    String id = scanner.nextLine();
                    System.out.print("Name: ");
                    String name = scanner.nextLine();
                    System.out.print("Category: ");
                    String category = scanner.nextLine();
                    System.out.print("Price: ");
                    double price = scanner.nextDouble();
                    System.out.print("Rating: ");
                    double rating = scanner.nextDouble();
                    System.out.print("Stock: ");
                    int stock = scanner.nextInt();
                    system.addProduct(id, name, category, price, rating, stock);
                    break;
                case 2:
                    System.out.print("Product ID: ");
                    id = scanner.nextLine();
                    system.removeProduct(id);
                    break;
                case 3:
                    System.out.print("Customer ID: ");
                    String cid = scanner.nextLine();
                    System.out.print("Name: ");
                    String cname = scanner.nextLine();
                    System.out.print("Preference (CHEAP/STANDARD/EXPENSIVE): ");
                    PricePreference pref = PricePreference.valueOf(scanner.nextLine().toUpperCase());
                    system.addCustomer(cid, cname, pref);
                    break;
                case 4:
                    System.out.print("Customer ID: ");
                    cid = scanner.nextLine();
                    System.out.print("Product ID: ");
                    id = scanner.nextLine();
                    system.addToCart(cid, id);
                    break;
                case 5:
                    System.out.print("Customer ID: ");
                    cid = scanner.nextLine();
                    system.undo(cid);
                    break;
                case 6:
                    System.out.print("Customer ID: ");
                    cid = scanner.nextLine();
                    system.checkout(cid);
                    break;
                case 7:
                    System.out.print("Category: ");
                    category = scanner.nextLine();
                    System.out.print("Preference (CHEAP/STANDARD/EXPENSIVE): ");
                    pref = PricePreference.valueOf(scanner.nextLine().toUpperCase());
                    Product rec = system.recommendBestProduct(category, pref);
                    System.out.println("Recommended: " + (rec != null ? rec : "None"));
                    break;
                case 8:
                    System.out.print("Threshold: ");
                    int thresh = scanner.nextInt();
                    List<Product> alerts = system.getLowStockAlerts(thresh);
                    System.out.println("Low Stock: " + alerts);
                    break;
                case 9:
                    System.out.print("Location 1: ");
                    String u = scanner.nextLine();
                    System.out.print("Location 2: ");
                    String v = scanner.nextLine();
                    system.addSupplierRoute(u, v);
                    break;
                case 10:
                    System.out.print("Start: ");
                    String start = scanner.nextLine();
                    System.out.print("End: ");
                    String end = scanner.nextLine();
                    List<String> path = system.getSupplierRoute(start, end);
                    System.out.println("Route: " + path);
                    break;
                case 11:
                    System.exit(0);
                    break;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }
}