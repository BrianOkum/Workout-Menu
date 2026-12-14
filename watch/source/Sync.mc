import Toybox.Application;
import Toybox.Communications;
import Toybox.Lang;
import Toybox.Time;
import Toybox.Time.Gregorian;
import Toybox.WatchUi;

// Messages, both as Dictionaries:
//   watch -> phone  {"t" => "sync"}                 please send the workouts
//   watch -> phone  {"t" => "done", "id" => id}     workout finished on the watch
//   phone -> watch  {"t" => "workouts", "w" => [ {"id", "n", "e" => [[name, category], ...]}, ... ]}
module Sync {
    // Shown instead of the "Synced ..." time while a sync is in flight or has failed.
    var status = null;

    function request() {
        status = "Syncing...";
        Communications.transmit({"t" => "sync"}, null, new SyncListener());
        WorkoutList.refreshSyncItem();
    }

    function sendDone(id) {
        Communications.transmit({"t" => "done", "id" => id}, null, new QuietListener());
    }

    function receive(data) {
        if (!(data instanceof Lang.Dictionary)) {
            return;
        }
        var t = data["t"];
        if (t == null || !t.equals("workouts")) {
            return;
        }
        var list = data["w"];
        if (!(list instanceof Lang.Array)) {
            return;
        }
        Data.save(list);
        status = null;
        WorkoutList.rebuild();
    }

    function statusText() {
        if (status != null) {
            return status;
        }
        var at = Application.Storage.getValue("syncedAt");
        if (at == null) {
            return "Not synced yet";
        }
        var info = Gregorian.info(new Time.Moment(at), Time.FORMAT_SHORT);
        var h = info.hour % 12;
        if (h == 0) {
            h = 12;
        }
        var ampm = info.hour < 12 ? "a" : "p";
        return "Synced " + info.month + "/" + info.day + " " + h + ":" + info.min.format("%02d") + ampm;
    }
}

class SyncListener extends Communications.ConnectionListener {
    function initialize() {
        ConnectionListener.initialize();
    }

    function onComplete() {
        if (Sync.status != null) {
            Sync.status = "Waiting for phone...";
        }
        WorkoutList.refreshSyncItem();
    }

    function onError() {
        Sync.status = "Phone app not reachable";
        WorkoutList.refreshSyncItem();
    }
}

class QuietListener extends Communications.ConnectionListener {
    function initialize() {
        ConnectionListener.initialize();
    }

    function onComplete() {
    }

    function onError() {
    }
}
