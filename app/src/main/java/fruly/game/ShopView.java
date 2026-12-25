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
                0xff935210, listener::onBackRequested);
        addSkin(SkinCatalog.Id.KIWI, R.string.kiwi_short, R.string.skin_kiwi_description,
                0xff416e21, listener);
        addSkin(SkinCatalog.Id.DRAGON_FRUIT, R.string.dragon_short, R.string.skin_dragon_description,
                0xffac2161, listener);
    }

    private void addSkin(SkinCatalog.Id skin, int label, int description, int color, Listener listener) {
        addProduct(new Product(skin.displayName, label, description, skin.cost, color) {
            @Override GLSurfaceView preview(Context context) { return new SkinPreviewView(context, skin); }
            @Override boolean owned() { return profile.isSkinOwned(skin); }
            @Override boolean purchase() { return listener.onPurchaseRequested(skin); }
            @Override String requirement() {
                int best = profile.getBestSteps();
                return best >= skin.requiredSteps ? null : getResources().getQuantityString(
                        R.plurals.skin_dragon_progress_plural, best, best, skin.requiredSteps);
            }
        });
    }
}
