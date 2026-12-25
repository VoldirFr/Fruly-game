package fruly.game;

import java.util.Collection;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.Set;

final class SkinInventory {
    private final EnumSet<SkinCatalog.Id> ownedSkins =
            EnumSet.of(SkinCatalog.Id.STRAWBERRY);
    private SkinCatalog.Id selectedSkin = SkinCatalog.Id.STRAWBERRY;

    SkinInventory() {
        this(null, null);
    }

    SkinInventory(Collection<String> ownedIds, String selectedId) {
        if (ownedIds != null) {
            for (String ownedId : ownedIds) {
                SkinCatalog.Id skin = SkinCatalog.fromStorage(ownedId);
                if (skin != null) {
                    ownedSkins.add(skin);
                }
            }
        }
        SkinCatalog.Id savedSelection = SkinCatalog.fromStorage(selectedId);
        // Older profiles could select the free slices without writing an inventory.
        if (savedSelection == SkinCatalog.Id.BANANA || savedSelection == SkinCatalog.Id.MANGO) {
            ownedSkins.add(savedSelection);
        }
        if (savedSelection != null && ownedSkins.contains(savedSelection)) {
            selectedSkin = savedSelection;
        }
    }

    synchronized boolean isOwned(SkinCatalog.Id skin) {
        return skin != null && ownedSkins.contains(skin);
    }

    synchronized SkinCatalog.Id getSelectedSkin() {
        return selectedSkin;
    }

    synchronized Set<SkinCatalog.Id> getOwnedSkins() {
        return EnumSet.copyOf(ownedSkins);
    }

    synchronized boolean select(SkinCatalog.Id skin) {
        if (!isOwned(skin)) {
            return false;
        }
        selectedSkin = skin;
        return true;
    }

    synchronized void unlock(SkinCatalog.Id skin) {
        if (skin != null) {
            ownedSkins.add(skin);
        }
    }

    synchronized Set<String> getOwnedStorageIds() {
        Set<String> result = new LinkedHashSet<>();
        for (SkinCatalog.Id skin : SkinCatalog.Id.values()) {
            if (ownedSkins.contains(skin)) {
                result.add(skin.storageId);
            }
        }
        return result;
    }

    synchronized String getSelectedStorageId() {
        return selectedSkin.storageId;
    }
}
