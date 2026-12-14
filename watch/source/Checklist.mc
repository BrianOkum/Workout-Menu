import Toybox.Lang;
import Toybox.WatchUi;

// One workout: its exercises in order, each with a checkbox.
// Checks are kept for the rest of the day, so leaving and coming back keeps your place.
module Checklist {
    function build(id) {
        var ex = Data.exercises(id);
        var done = Data.checked(id);
        var menu = new WatchUi.CheckboxMenu({:title => Data.nameOf(id)});
        for (var i = 0; i < ex.size(); i++) {
            menu.addItem(new WatchUi.CheckboxMenuItem(ex[i][0], ex[i][1], i, done.indexOf(i) >= 0, null));
        }
        return menu;
    }
}

class ChecklistDelegate extends WatchUi.Menu2InputDelegate {
    var workoutId;

    function initialize(id) {
        Menu2InputDelegate.initialize();
        workoutId = id;
    }

    // The checkbox has already flipped by the time this runs.
    function onSelect(item) {
        var i = item.getId();
        var list = Data.checked(workoutId);
        var at = list.indexOf(i);
        if (item.isChecked()) {
            if (at < 0) {
                list.add(i);
            }
        } else if (at >= 0) {
            list.remove(i);
        }
        Data.setChecked(workoutId, list);
        var total = Data.exercises(workoutId).size();
        if (total > 0 && list.size() == total && !Data.doneToday(workoutId)) {
            WatchUi.pushView(new WatchUi.Confirmation("All done. Finish workout?"), new FinishDelegate(workoutId), WatchUi.SLIDE_UP);
        }
    }

    function onBack() {
        WorkoutList.rebuild();
        WatchUi.popView(WatchUi.SLIDE_RIGHT);
    }
}

class FinishDelegate extends WatchUi.ConfirmationDelegate {
    var workoutId;

    function initialize(id) {
        ConfirmationDelegate.initialize();
        workoutId = id;
    }

    function onResponse(response) {
        if (response == WatchUi.CONFIRM_YES) {
            Data.markDone(workoutId);
            Sync.sendDone(workoutId);
            if (WatchUi has :showToast) {
                WatchUi.showToast("Workout finished", null);
            }
        }
        return true;
    }
}
