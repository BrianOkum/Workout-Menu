import Toybox.Application;
import Toybox.Communications;
import Toybox.Lang;
import Toybox.WatchUi;

// Entry point. Opens on the list of workouts synced from the phone,
// and asks the phone for a fresh copy every time it starts.
class WorkoutWatchApp extends Application.AppBase {

    function initialize() {
        AppBase.initialize();
    }

    function onStart(state) {
        if (Communications has :registerForPhoneAppMessages) {
            Communications.registerForPhoneAppMessages(method(:onPhoneMessage));
        }
        Sync.request();
    }

    function onStop(state) {
    }

    function getInitialView() {
        var menu = new WatchUi.Menu2({:title => "Workouts"});
        WorkoutList.attach(menu);
        return [menu, new WorkoutListDelegate()];
    }

    function onPhoneMessage(msg) {
        Sync.receive(msg.data);
    }
}
