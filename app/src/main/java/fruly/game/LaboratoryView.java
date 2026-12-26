package fruly.game;

import android.annotation.SuppressLint;
import android.content.Context;
import android.opengl.GLSurfaceView;

@SuppressLint("ViewConstructor")
final class LaboratoryView extends CatalogView {
    interface Listener {
        boolean onPurchaseRequested(boolean bucket);
        void onBackRequested();
    }

    LaboratoryView(Context context, PlayerProfile profile, Listener listener) {
        super(context, profile, R.string.menu_laboratory, R.string.laboratory_hint,
                OrchardStyle.PINE, listener::onBackRequested);
        addBonus(context, profile, listener, false);
        addBonus(context, profile, listener, true);
    }

    private void addBonus(Context context, PlayerProfile profile, Listener listener, boolean bucket) {
        addProduct(new Product(context.getString(bucket ? R.string.bucket_name : R.string.matcha_name),
                bucket ? R.string.bucket_short : R.string.matcha_short,
                bucket ? R.string.bucket_description : R.string.matcha_description,
                MatchaProduct.cost(0), bucket ? OrchardStyle.BERRY : 0xff22704c) {
            private int level() { return profile.bonusLevel(bucket); }
            @Override int price() { return MatchaProduct.cost(level()); }
            @Override GLSurfaceView preview(Context ctx) { return new LaboratoryItemView(ctx, bucket); }
            @Override boolean owned() { return level() == MatchaProduct.MAX_LEVEL; }
            @Override int badgeLabel() { return R.string.bonus_max; }
            @Override int ownedLabel() { return R.string.bonus_complete; }
            @Override String details(Context ctx) {
                int n = level();
                String duration = n == 0 || owned()
                        ? ctx.getString(R.string.bonus_time, MatchaProduct.seconds(Math.max(n,1)))
                        : ctx.getString(R.string.bonus_next, MatchaProduct.seconds(n),
                                MatchaProduct.seconds(n+1), MatchaProduct.seconds(n+1)-MatchaProduct.seconds(n));
                return super.details(ctx) + "\n\n" + duration;
            }
            @Override String action(Context ctx) {
                return level() == 0 ? super.action(ctx) : ctx.getString(R.string.bonus_upgrade, price());
            }
            @Override boolean purchase() { return listener.onPurchaseRequested(bucket); }
        });
    }
}
