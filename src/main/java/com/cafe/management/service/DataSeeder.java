package com.cafe.management.service;

import com.cafe.management.dao.*;
import com.cafe.management.model.*;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;

public class DataSeeder {

    private final TenantDAO tenantDAO = new TenantDAO();
    private final CafeTableDAO tableDAO = new CafeTableDAO();
    private final MenuCategoryDAO categoryDAO = new MenuCategoryDAO();
    private final MenuItemDAO menuItemDAO = new MenuItemDAO();

    public void seedIfEmpty() throws SQLException {
        if (tenantDAO.count() == 0) {
            System.out.println(">>> Seeding MySQL database with sample Multi-Tenant Cafe data...");

            Tenant tenant = new Tenant("cafe-central", "Cafe Central & Bistro", "$", 5.0);
            tenant = tenantDAO.save(tenant);

            List<Object[]> tableDefs = Arrays.asList(
                new Object[]{"Table 01", 2},
                new Object[]{"Table 02", 4},
                new Object[]{"Table 03", 4},
                new Object[]{"Table 04", 6},
                new Object[]{"Table 05", 2},
                new Object[]{"Table 06 (Patio)", 4}
            );

            for (Object[] def : tableDefs) {
                String num = (String) def[0];
                int cap = (int) def[1];
                String token = tenant.getSlug() + "-" + num.replace(" ", "").toLowerCase();
                CafeTable table = new CafeTable(tenant, num, cap, token);
                tableDAO.save(table);
            }

            MenuCategory catCoffees = categoryDAO.save(new MenuCategory(tenant, "Artisanal Coffees", 1));
            MenuCategory catBurgers = categoryDAO.save(new MenuCategory(tenant, "Gourmet Burgers & Sandwiches", 2));
            MenuCategory catPastas = categoryDAO.save(new MenuCategory(tenant, "Fresh Pastas & Mains", 3));
            MenuCategory catDesserts = categoryDAO.save(new MenuCategory(tenant, "Desserts & Shakes", 4));

            List<MenuItem> items = Arrays.asList(
                new MenuItem(tenant, catCoffees, "Double Shot Espresso", "Rich intense aroma with velvety crema", 3.99, "VEGAN", "https://images.unsplash.com/photo-1510591509098-f4fdc6d0ff04?w=500"),
                new MenuItem(tenant, catCoffees, "Vanilla Bean Latte", "Espresso, steamed oat milk, homemade vanilla bean syrup", 5.49, "VEG", "https://images.unsplash.com/photo-1570968915860-54d5c301fa9f?w=500"),
                new MenuItem(tenant, catCoffees, "Hazelnut Cold Brew", "Steeped 18 hours with toasted hazelnut foam", 5.99, "VEG", "https://images.unsplash.com/photo-1517701604599-bb29b565090c?w=500"),

                new MenuItem(tenant, catBurgers, "Truffle Mushroom Burger", "Angus patty, sautéed wild mushrooms, truffle aioli, brioche", 14.99, "NON_VEG", "https://images.unsplash.com/photo-1568901346375-23c9450c58cd?w=500"),
                new MenuItem(tenant, catBurgers, "Avocado Pesto Panini", "Fresh mozzarella, vine tomatoes, avocado, basil pesto", 11.49, "VEG", "https://images.unsplash.com/photo-1528735602780-2552fd46c7af?w=500"),

                new MenuItem(tenant, catPastas, "Creamy Wild Mushroom Penne", "Parmigiano-Reggiano, thyme, roasted garlic cream", 13.99, "VEG", "https://images.unsplash.com/photo-1621996346565-e3d5d6281293?w=500"),
                new MenuItem(tenant, catPastas, "Grilled Salmon Quinoa Bowl", "Wild salmon, avocado, roasted kale, citrus vinaigrette", 16.99, "NON_VEG", "https://images.unsplash.com/photo-1546069901-ba9599a7e63c?w=500"),

                new MenuItem(tenant, catDesserts, "Classic Chocolate Lava Cake", "Warm molten fudge center with Belgian vanilla gelato", 7.99, "VEG", "https://images.unsplash.com/photo-1606313564200-e75d5e30476c?w=500"),
                new MenuItem(tenant, catDesserts, "Salted Caramel Milkshake", "Creamy vanilla ice cream, sea salt caramel swirl, whipped cream", 6.49, "VEG", "https://images.unsplash.com/photo-1572490122747-3968b75cc699?w=500")
            );

            for (MenuItem item : items) {
                menuItemDAO.save(item);
            }

            System.out.println(">>> MySQL Data seeding complete!");
        }
    }
}
