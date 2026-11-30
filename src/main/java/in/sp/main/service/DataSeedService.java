package in.sp.main.service;

import in.sp.main.entity.ArtistFolder;
import in.sp.main.entity.SubscriptionPass;
import in.sp.main.repository.ArtistFolderRepository;
import in.sp.main.repository.SubscriptionPassRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Seeds the 3 Casting Subscription Pass catalog tiers and provides default artist folders
 * for newly onboarded Casting Companies. Demo casting studios and sample artist profiles are
 * intentionally excluded so all casting workflows use real accounts.
 */
@Component
public class DataSeedService implements CommandLineRunner {

    private final SubscriptionPassRepository passRepo;
    private final ArtistFolderRepository folderRepo;

    public DataSeedService(SubscriptionPassRepository passRepo,
                           ArtistFolderRepository folderRepo) {
        this.passRepo = passRepo;
        this.folderRepo = folderRepo;
    }

    @Override
    public void run(String... args) {
        seedPasses();
    }

    private void seedPasses() {
        if (passRepo.count() > 0) return;

        SubscriptionPass p1 = new SubscriptionPass();
        p1.setPassCode("PASS_1_CONTACT");
        p1.setPassName("Contact View Pass");
        p1.setSubtitle("Ideal for one-time projects");
        p1.setBasePriceInr(3999);
        p1.setDefaultMonths(1);
        p1.setContactViewsLimit(50);
        p1.setContactViewsLabel("50");
        p1.setPortfolioViewsLimit(150);
        p1.setPortfolioViewsLabel("150");
        p1.setInviteAuditionLimit(50);
        p1.setZeroCommission(true);
        p1.setOrganiseFolders(true);
        p1.setSocialShare(true);
        p1.setProjectPromotionQuota(0);
        p1.setProjectPromotionLabel("—");
        p1.setCallbackSupport("—");
        p1.setDisplayOrder(1);

        SubscriptionPass p2 = new SubscriptionPass();
        p2.setPassCode("PASS_2_PROMOTION");
        p2.setPassName("Project Promotion Pass");
        p2.setSubtitle("Get up to 10x more artist applications");
        p2.setBasePriceInr(4999);
        p2.setDefaultMonths(1);
        p2.setContactViewsLimit(250);
        p2.setContactViewsLabel("All applications of Promoted Project");
        p2.setPortfolioViewsLimit(1000);
        p2.setPortfolioViewsLabel("All applications of Promoted Project");
        p2.setInviteAuditionLimit(100);
        p2.setZeroCommission(true);
        p2.setOrganiseFolders(true);
        p2.setSocialShare(true);
        p2.setProjectPromotionQuota(1);
        p2.setProjectPromotionLabel("1");
        p2.setCallbackSupport("—");
        p2.setDisplayOrder(2);

        SubscriptionPass p3 = new SubscriptionPass();
        p3.setPassCode("PASS_3_SUBSCRIPTION");
        p3.setPassName("Subscription Pass");
        p3.setSubtitle("For Contact View, Project Promotion & Unlimited Benefits");
        p3.setBadgeText("Recommended for regular requirements");
        p3.setBasePriceInr(15000);
        p3.setDefaultMonths(3);
        p3.setContactViewsLimit(1500);
        p3.setContactViewsLabel("500 / month");
        p3.setPortfolioViewsLimit(-1);
        p3.setPortfolioViewsLabel("Unlimited");
        p3.setInviteAuditionLimit(2000);
        p3.setZeroCommission(true);
        p3.setOrganiseFolders(true);
        p3.setSocialShare(true);
        p3.setProjectPromotionQuota(1);
        p3.setProjectPromotionLabel("1 / quarter");
        p3.setCallbackSupport("Supported");
        p3.setDisplayOrder(3);

        passRepo.saveAll(List.of(p1, p2, p3));
    }

    public List<ArtistFolder> createDefaultFolders(Long companyId) {
        if (!folderRepo.findByCompanyIdOrderByIdAsc(companyId).isEmpty()) {
            return folderRepo.findByCompanyIdOrderByIdAsc(companyId);
        }
        List<String> names = List.of("Actors / Models", "Writers", "Anchors / VO Artist", "Photographers", "Singers");
        return names.stream().map(name -> {
            ArtistFolder f = new ArtistFolder();
            f.setCompanyId(companyId);
            f.setFolderName(name);
            return folderRepo.save(f);
        }).toList();
    }
}
