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
            FinishMenu.show(workoutId);
        }
    }

    function onBack() {
        WorkoutList.rebuild();
        WatchUi.popView(WatchUi.SLIDE_RIGHT);
    }
}

// Shown when every exercise is checked: Finish (green check), Finish & save (quick workout only),
// Not yet (red X).
module FinishMenu {
    function show(id) {
        var menu = new WatchUi.Menu2({:title => "All done?"});
        menu.addItem(new WatchUi.IconMenuItem("Finish", "Mark it done", :finish,
            WatchUi.loadResource(Rez.Drawables.IconCheck), null));
        if (Data.isQuick(id)) {
            menu.addItem(new WatchUi.IconMenuItem("Finish & save", "Add to your workouts", :save,
                WatchUi.loadResource(Rez.Drawables.IconSave), null));
        }
        menu.addItem(new WatchUi.IconMenuItem("Not yet", "Keep going", :cancel,
            WatchUi.loadResource(Rez.Drawables.IconClose), null));
        WatchUi.pushView(menu, new FinishMenuDelegate(id), WatchUi.SLIDE_UP);
    }
}

class FinishMenuDelegate extends WatchUi.Menu2InputDelegate {
    var workoutId;

    function initialize(id) {
        Menu2InputDelegate.initialize();
        workoutId = id;
    }

    function onSelect(item) {
        var choice = item.getId();
        if (choice == :finish || choice == :save) {
            var save = choice == :save;
            Data.markDone(workoutId);
            Sync.sendDone(workoutId, save);
            if (WatchUi has :showToast) {
                WatchUi.showToast(save ? "Saved to your workouts" : "Workout finished", null);
            }
        }
        WatchUi.popView(WatchUi.SLIDE_DOWN);
    }
}
