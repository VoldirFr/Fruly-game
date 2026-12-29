package fruly.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.opengl.GLSurfaceView;

@SuppressLint("ViewConstructor")
final class ShopView extends CatalogView {
    interface Listener {
        boolean onPurchaseRequested(SkinCatalog.Id skin);
        void onBackRequested();
    }

    ShopView(Context context, PlayerProfile profile, Listener listener) {
        super(context, profile, R.string.menu_shop, R.string.shop_skins_hint,
                OrchardStyle.PINE, listener::onBackRequested);
        addSkin(SkinCatalog.Id.MANGO, R.string.mango_short, R.string.skin_mango_description,
                0xffb04b04, listener);
        addSkin(SkinCatalog.Id.KIWI, R.string.kiwi_short, R.string.skin_kiwi_description,
                0xff416e21, listener);
        addSkin(SkinCatalog.Id.PINEAPPLE, R.string.pineapple_short, R.string.skin_pineapple_description,
                0xff956107, listener);
        addSkin(SkinCatalog.Id.FIG, R.string.fig_short, R.string.skin_fig_description,
                0xff22583d, listener);
        addSkin(SkinCatalog.Id.PEACH, R.string.peach_short, R.string.skin_peach_description,
                0xffbf4174, listener);
        addSkin(SkinCatalog.Id.DRAGON_FRUIT, R.string.dragon_short, R.string.skin_dragon_description,
                0xffac2161, listener);
        addSkin(SkinCatalog.Id.BANANA, R.string.banana_short, R.string.skin_banana_description,
                0xff92611b, listener);
        addSkin(SkinCatalog.Id.YOGURT_STRAWBERRY,R.string.pink_pot,R.string.pink_pot_info,0xffcb3058,listener);
        addSkin(SkinCatalog.Id.YOGURT_BLUEBERRY,R.string.blue_pot,R.string.blue_pot_info,0xff5746a3,listener);
    }

    private void addSkin(SkinCatalog.Id skin, int label, int description, int color, Listener listener) {
        if (!SkinCatalog.isPurchasable(skin)) return;
        addProduct(new Product(skin.displayName, label, description, skin.cost, color) {
            @Override GLSurfaceView preview(Context context) { return new SkinPreviewView(context, skin); }
            @Override boolean owned() { return profile.isSkinOwned(skin); }
            @Override String requirement() {
                int best = profile.getBestSteps();
                return best >= skin.requiredSteps ? null : getContext().getString(
                        R.string.skin_step_progress, best, skin.requiredSteps);
            }
            @Override boolean purchase() { return listener.onPurchaseRequested(skin); }
        });
    }
}
