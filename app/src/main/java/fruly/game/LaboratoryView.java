package fruly.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.opengl.GLSurfaceView;

@SuppressLint("ViewConstructor")
final class LaboratoryView extends CatalogView {
    interface Listener {
        boolean onPurchaseRequested();
        void onBackRequested();
    }

    LaboratoryView(Context context, PlayerProfile profile, Listener listener) {
        super(context, profile, R.string.menu_laboratory, R.string.laboratory_hint,
                OrchardStyle.PINE, listener::onBackRequested);
        addProduct(new Product(context.getString(R.string.matcha_name), R.string.matcha_short,
                R.string.matcha_description, MatchaProduct.COST, 0xff22704c) {
            @Override GLSurfaceView preview(Context ctx) { return new LaboratoryItemView(ctx); }
            @Override boolean owned() { return profile.isMatchaOwned(); }
            @Override int ownedLabel() { return R.string.matcha_unlocked; }
            @Override boolean purchase() { return listener.onPurchaseRequested(); }
        });
    }
}
