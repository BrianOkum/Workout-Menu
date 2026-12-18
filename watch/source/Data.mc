import Toybox.Application;
import Toybox.Lang;
import Toybox.Time;

// Everything the watch keeps between launches, in Application.Storage:
//   "idx"        Array of [workoutId, name, exerciseCount, isQuick]
//   "w_<id>"     Array of [exerciseName, categoryName], in workout order
//   "chk_<id>"   [day, Array of checked exercise positions]  (resets each day)
//   "done_<id>"  day the workout was last finished on the watch
//   "syncedAt"   time of the last successful sync
module Data {

    function index() {
        var idx = Application.Storage.getValue("idx");
        return idx == null ? [] : idx;
    }

    function exercises(id) {
        var ex = Application.Storage.getValue("w_" + id);
        return ex == null ? [] : ex;
    }

    function nameOf(id) {
        var idx = index();
        for (var i = 0; i < idx.size(); i++) {
            if (idx[i][0].equals(id)) {
                return idx[i][1];
            }
        }
        return "Workout";
    }

    // The quick workout comes from Quick create on the phone and isn't saved there yet.
    function isQuick(id) {
        var idx = index();
        for (var i = 0; i < idx.size(); i++) {
            if (idx[i][0].equals(id)) {
                return idx[i].size() > 3 && idx[i][3] == true;
            }
        }
        return false;
    }

    function today() {
        return Time.today().value() / 86400;
    }

    function checked(id) {
        var c = Application.Storage.getValue("chk_" + id);
        if (c == null || c[0] != today()) {
            return [];
        }
        return c[1];
    }

    function setChecked(id, list) {
        Application.Storage.setValue("chk_" + id, [today(), list]);
    }

    function doneToday(id) {
        var d = Application.Storage.getValue("done_" + id);
        return d != null && d == today();
    }

    function markDone(id) {
        Application.Storage.setValue("done_" + id, today());
    }

    // Replaces the stored workouts with the list the phone sent.
    function save(list) {
        var old = index();
        for (var i = 0; i < old.size(); i++) {
            Application.Storage.deleteValue("w_" + old[i][0]);
        }
        var idx = [];
        for (var i = 0; i < list.size(); i++) {
            var w = list[i];
            var ex = w["e"];
            if (ex == null) {
                ex = [];
            }
            idx.add([w["id"], w["n"], ex.size(), w["q"] == true]);
            Application.Storage.setValue("w_" + w["id"], ex);
        }
        Application.Storage.setValue("idx", idx);
        Application.Storage.setValue("syncedAt", Time.now().value());
    }
}
