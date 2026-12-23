package com.maakehaathkeladdu.config;

import com.maakehaathkeladdu.model.*;
import com.maakehaathkeladdu.repo.ProductRepository;
import com.maakehaathkeladdu.repo.ReviewRepository;
import com.maakehaathkeladdu.repo.SettingsRepository;
import com.maakehaathkeladdu.service.SettingsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Seeds settings and the starter menu the first time the database is empty. */
@Slf4j
@Component
@RequiredArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private final SettingsRepository settingsRepo;
    private final SettingsService settingsService;
    private final ProductRepository products;
    private final ReviewRepository reviews;

    @Value("${app.admin.default-pin}")
    private String defaultPin;

    @Override
    @Transactional
    public void run(String... args) {
        if (settingsRepo.count() == 0) {
            ShopSettings s = new ShopSettings();
            s.setWhatsappNumber("919999999999"); // placeholder: change in Admin > Settings
            s.setUpiId("yourshop@upi");          // placeholder: change in Admin > Settings
            s.setAdminPinHash(settingsService.hashPin(defaultPin));
            settingsRepo.save(s);
            log.info("Seeded shop settings. Default admin PIN is in effect, change it in Admin > Settings.");
        }
        if (products.count() == 0) {
            seedProducts();
            log.info("Seeded starter products.");
        }
    }

    private void seedProducts() {
        Product ghee = product("Desi Ghee Besan Laddu", Categories.DESI_GHEE, "#E3A21A",
                "Slow-roasted besan folded with pure desi ghee, the way it is made at home for festivals and for no reason at all.",
                "Besan (gram flour), desi ghee, powdered sugar, cardamom, chopped almonds",
                "Traditionally enjoyed as an energy-rich sweet. Made with ghee and gram flour, no preservatives added.",
                "Best within 15 days at room temperature; 30 days in the fridge.",
                v("500g", 500, 450), v("1kg", 1000, 850));

        Product gond = product("Gond ka Laddu", Categories.GOND, "#B5651D",
                "Edible gum (gond) crisped in ghee, with dry fruits and jaggery. A winter classic, rich and crunchy.",
                "Gond (edible gum), whole wheat flour, desi ghee, jaggery, almonds, cashews, dry coconut, dried ginger, cardamom",
                "Traditionally made for winter and for new mothers, as a warming, nourishing sweet.",
                "Best within 30 days in an airtight container.",
                v("500g", 500, 650), v("1kg", 1000, 1250));

        Product methi = product("Methi ka Laddu", Categories.METHI, "#8A6A22",
                "A grandmother's recipe: fenugreek seeds, whole wheat and jaggery in ghee, with a gentle bittersweet taste.",
                "Methi (fenugreek) seeds, whole wheat flour, desi ghee, jaggery, dry fruits, dried ginger, edible gum",
                "Traditionally eaten in winter, and after childbirth in many Indian homes.",
                "Best within 30 days in an airtight container.",
                v("500g", 500, 550), v("1kg", 1000, 1050));

        Product combo = product("Family Taste Combo", Categories.COMBOS, "#C77B1E",
                "Our three best sellers in one box: Desi Ghee, Gond and Methi laddus, 250g each. Good for gifting and for trying everything.",
                "Contains all three laddus: besan, gond and methi. See each laddu for its full ingredient list.",
                "A mixed box so the whole family finds a favourite.",
                "Best within 15 days; keep in an airtight container.",
                v("750g combo", 750, 799), v("1.5kg combo", 1500, 1499));

        products.save(ghee);
        products.save(gond);
        products.save(methi);
        products.save(combo);

        review(ghee, "Neha S.", 5, "Taste exactly like my nani's laddus. The ghee aroma is wonderful.");
        review(ghee, "Rohit K.", 4, "Soft and not too sweet. Packing was neat.");
        review(gond, "Anita M.", 5, "Crunchy, rich and perfect for winter evenings.");
        review(methi, "Sunita P.", 5, "Not bitter at all. My mother loved it.");
        review(methi, "Vikram D.", 4, "Different and tasty. Will order the 1kg next time.");
        review(combo, "Priya R.", 5, "Ordered as a Diwali gift. Everyone asked where it came from.");
    }

    private Product product(String name, String category, String color, String description, String ingredients,
                            String benefits, String shelfLife, ProductVariant... variants) {
        Product p = new Product();
        p.setName(name);
        p.setCategory(category);
        p.setColorHex(color);
        p.setDescription(description);
        p.setIngredients(ingredients);
        p.setBenefits(benefits);
        p.setShelfLife(shelfLife);
        for (ProductVariant variant : variants) {
            variant.setProduct(p);
            p.getVariants().add(variant);
        }
        return p;
    }

    private ProductVariant v(String label, int grams, int price) {
        ProductVariant pv = new ProductVariant();
        pv.setLabel(label);
        pv.setWeightGrams(grams);
        pv.setPrice(price);
        return pv;
    }

    private void review(Product p, String author, int rating, String comment) {
        Review r = new Review();
        r.setProductId(p.getId());
        r.setAuthor(author);
        r.setRating(rating);
        r.setComment(comment);
        reviews.save(r);
    }
}
