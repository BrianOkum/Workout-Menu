import Toybox.Lang;
import Toybox.WatchUi;

// The first screen: one row per synced workout, then "Sync with phone".
module WorkoutList {
    var menu = null;
    var count = 0;

    function attach(m) {
        menu = m;
        count = 0;
        fill();
    }

    function fill() {
        if (menu == null) {
            return;
        }
        var idx = Data.index();
        if (idx.size() == 0) {
            menu.addItem(new WatchUi.MenuItem("No workouts yet", "Open the phone app", "none", null));
            count++;
        }
        for (var i = 0; i < idx.size(); i++) {
            var id = idx[i][0];
            menu.addItem(new WatchUi.MenuItem(idx[i][1], subLabelFor(id, idx[i][2]), id, null));
            count++;
        }
        menu.addItem(new WatchUi.MenuItem("Sync with phone", Sync.statusText(), "sync", null));
        count++;
    }

    function subLabelFor(id, n) {
        var prefix = Data.isQuick(id) ? "Quick - " : "";
        if (Data.doneToday(id)) {
            return prefix + "Done today";
        }
        var c = Data.checked(id).size();
        if (c > 0) {
            return prefix + c + "/" + n + " done";
        }
        return prefix + n + (n == 1 ? " exercise" : " exercises");
    }

    function rebuild() {
        if (menu == null) {
            return;
        }
        for (var i = 0; i < count; i++) {
            menu.deleteItem(0);
        }
        count = 0;
        fill();
        WatchUi.requestUpdate();
    }

    function refreshSyncItem() {
        if (menu == null) {
            return;
        }
        var i = menu.findItemById("sync");
        if (i >= 0) {
            var item = menu.getItem(i);
            if (item != null) {
                item.setSubLabel(Sync.statusText());
            }
        }
        WatchUi.requestUpdate();
    }
}

class WorkoutListDelegate extends WatchUi.Menu2InputDelegate {
    function initialize() {
        Menu2InputDelegate.initialize();
    }

    function onSelect(item) {
        var id = item.getId();
        if (id.equals("sync") || id.equals("none")) {
            Sync.request();
            return;
        }
        WatchUi.pushView(Checklist.build(id), new ChecklistDelegate(id), WatchUi.SLIDE_LEFT);
    }
}
