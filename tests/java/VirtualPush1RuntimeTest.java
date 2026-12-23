import de.mossgrabers.controller.ableton.push.PushControllerSetup;
import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.controller.ableton.push.mode.track.MasterMode;
import de.mossgrabers.controller.ableton.push.command.trigger.PageLeftCommand;
import de.mossgrabers.controller.ableton.push.controller.Push1DisplayLayout;
import de.mossgrabers.framework.configuration.ISettingsUI;
import de.mossgrabers.framework.controller.ButtonID;
import de.mossgrabers.framework.controller.ContinuousID;
import de.mossgrabers.framework.controller.ISetupFactory;
import de.mossgrabers.framework.controller.display.IGraphicDisplay;
import de.mossgrabers.framework.controller.display.ITextDisplay;
import de.mossgrabers.framework.controller.color.ColorManager;
import de.mossgrabers.framework.controller.color.ColorEx;
import de.mossgrabers.framework.controller.hardware.BindType;
import de.mossgrabers.framework.controller.hardware.IHwButton;
import de.mossgrabers.framework.controller.hardware.IHwContinuousControl;
import de.mossgrabers.framework.controller.hardware.IHwFader;
import de.mossgrabers.framework.controller.hardware.IHwLight;
import de.mossgrabers.framework.controller.hardware.IHwRelativeKnob;
import de.mossgrabers.framework.controller.valuechanger.RelativeEncoding;
import de.mossgrabers.framework.controller.hardware.IHwSurfaceFactory;
import de.mossgrabers.framework.daw.IApplication;
import de.mossgrabers.framework.daw.IProject;
import de.mossgrabers.framework.daw.clip.IClip;
import de.mossgrabers.framework.daw.data.IMasterTrack;
import de.mossgrabers.framework.daw.IHost;
import de.mossgrabers.framework.daw.constants.Capability;
import de.mossgrabers.framework.daw.constants.AutomationMode;
import de.mossgrabers.framework.daw.IModel;
import de.mossgrabers.framework.daw.IArranger;
import de.mossgrabers.framework.daw.IMixer;
import de.mossgrabers.framework.daw.ITransport;
import de.mossgrabers.framework.daw.IGroove;
import de.mossgrabers.framework.daw.GrooveParameterID;
import de.mossgrabers.framework.daw.data.bank.ITrackBank;
import de.mossgrabers.framework.daw.data.bank.IDeviceBank;
import de.mossgrabers.framework.daw.data.bank.IParameterPageBank;
import de.mossgrabers.framework.daw.data.IDeviceMetadata;
import de.mossgrabers.framework.daw.data.ICursorDevice;
import de.mossgrabers.framework.daw.data.ITrack;
import de.mossgrabers.framework.daw.data.IDrumDevice;
import de.mossgrabers.framework.daw.data.IDrumPad;
import de.mossgrabers.framework.daw.data.IMarker;
import de.mossgrabers.framework.daw.data.bank.IMarkerBank;
import de.mossgrabers.framework.daw.data.bank.IDrumPadBank;
import de.mossgrabers.framework.daw.clip.INoteClip;
import de.mossgrabers.framework.daw.clip.IStepInfo;
import de.mossgrabers.framework.daw.clip.DefaultStepInfo;
import de.mossgrabers.framework.daw.clip.NotePosition;
import de.mossgrabers.framework.daw.clip.StepState;
import de.mossgrabers.framework.daw.constants.Resolution;
import de.mossgrabers.framework.daw.constants.RecordQuantization;
import de.mossgrabers.controller.ableton.push.view.Chords2View;
import de.mossgrabers.controller.ableton.push.view.ChordsView;
import de.mossgrabers.controller.ableton.push.view.PrgChangeView;
import de.mossgrabers.controller.ableton.push.view.RaindropsView;
import de.mossgrabers.controller.ableton.push.view.SequencerView;
import de.mossgrabers.controller.ableton.push.view.PolySequencerView;
import de.mossgrabers.framework.view.AbstractPlayView;
import de.mossgrabers.framework.featuregroup.AbstractView;
import de.mossgrabers.framework.scale.Scales;
import de.mossgrabers.framework.view.sequencer.AbstractPolySequencerView;
import de.mossgrabers.controller.ableton.push.view.DrumView;
import de.mossgrabers.controller.ableton.push.view.Drum4View;
import de.mossgrabers.controller.ableton.push.view.Drum8View;
import de.mossgrabers.controller.ableton.push.view.Drum64View;
import de.mossgrabers.framework.daw.data.ICursorTrack;
import de.mossgrabers.framework.daw.data.ISlot;
import de.mossgrabers.framework.daw.data.bank.ISlotBank;
import de.mossgrabers.framework.daw.data.ISend;
import de.mossgrabers.framework.daw.data.IScene;
import de.mossgrabers.framework.daw.data.bank.ISceneBank;
import de.mossgrabers.framework.daw.data.bank.ISendBank;
import de.mossgrabers.framework.daw.data.bank.IParameterBank;
import de.mossgrabers.framework.parameter.IParameter;
import de.mossgrabers.framework.parameter.NoteAttribute;
import de.mossgrabers.framework.daw.midi.ArpeggiatorMode;
import de.mossgrabers.framework.daw.midi.IMidiAccess;
import de.mossgrabers.framework.daw.midi.IMidiInput;
import de.mossgrabers.framework.daw.midi.IMidiOutput;
import de.mossgrabers.framework.daw.midi.MidiConstants;
import de.mossgrabers.framework.scale.Scale;
import de.mossgrabers.framework.scale.Scales;
import de.mossgrabers.framework.command.core.ContinuousCommand;
import de.mossgrabers.framework.command.core.PitchbendCommand;
import de.mossgrabers.framework.command.core.TriggerCommand;
import de.mossgrabers.framework.mode.Modes;
import de.mossgrabers.controller.ableton.push.mode.device.DeviceParamsMode;
import de.mossgrabers.controller.ableton.push.mode.device.DeviceChainsMode;
import de.mossgrabers.controller.ableton.push.mode.device.DeviceBrowserMode;
import de.mossgrabers.controller.ableton.push.controller.Push1Display;
import de.mossgrabers.controller.ableton.push.controller.PushColorManager;
import de.mossgrabers.framework.featuregroup.AbstractFeatureGroup;
import de.mossgrabers.framework.daw.IBrowser;
import de.mossgrabers.framework.daw.data.IBrowserColumn;
import de.mossgrabers.framework.daw.data.IBrowserColumnItem;
import de.mossgrabers.framework.view.Views;
import de.mossgrabers.framework.utils.ButtonEvent;
import de.mossgrabers.framework.utils.TestCallback;
import de.mossgrabers.framework.observer.IValueObserver;
import de.mossgrabers.framework.observer.INoteObserver;

import java.lang.reflect.Array;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.lang.reflect.Type;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Iterator;
import java.util.EnumSet;
import java.util.Set;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.IOException;
import java.util.function.IntSupplier;
import java.util.function.IntConsumer;
import java.util.function.Supplier;
import java.util.function.Consumer;

/**
 * Boots the real PushControllerSetup against deterministic API-17 host/model
 * collaborators, then drives its bound production commands through virtual MIDI.
 */
public final class VirtualPush1RuntimeTest
{
    private static int lightsCreated;
    private static int lightsUpdated;
    private static final List<String> MODEL_ACTIONS = new java.util.ArrayList<> ();
    private static final List<INoteObserver> TRACK_NOTE_OBSERVERS = new java.util.ArrayList<> ();
    private static final List<IValueObserver<ITrackBank>> TRACK_BANK_OBSERVERS = new java.util.ArrayList<> ();
    private static boolean navigationContext;
    private static int deviceIndex = 4;
    private static int sceneIndex = 4;
    private static int trackIndex = 4;
    private static int parameterPageIndex = 1;
    private static boolean cursorDeviceExists;
    private static boolean deviceSlotExists;
    private static String virtualCursorDeviceName = "Virtual Device";
    private static int virtualCursorDevicePosition = 4;
    private static boolean virtualCursorDeviceNested;
    private static boolean virtualCursorDeviceHasLayers;
    private static boolean virtualDeviceParametersExist;
    private static boolean virtualCursorDeviceEnabled = true;
    private static boolean virtualCursorDeviceExpanded;
    private static boolean virtualCursorDeviceParametersVisible;
    private static boolean virtualCursorDevicePinned;
    private static boolean virtualCursorDeviceWindowOpen;
    private static String [] virtualSlotChains = { "Chain 1", "Chain 2", "Chain 3", "Chain 4", "Chain 5", "Chain 6", "Chain 7", "Chain 8" };
    private static String [] virtualDeviceBankNames = { "Device 0", "Device 1", "Device 2", "Device 3", "Device 4", "Device 5", "Device 6", "Device 7" };
    private static boolean virtualParentNestedAfterSelect;
    private static boolean virtualParentHasLayersAfterSelect;
    private static boolean virtualSuppressParentCursorUpdate;
    private static boolean virtualSuppressChainCursorUpdate;
    private static String [] virtualParameterPages = { "Page 0", "Page 1", "Page 2", "Page 3", "Page 4", "Page 5", "Page 6", "Page 7" };
    // Model API capabilities independently; Bitwig hosts may support one feature but not another.
    private static final EnumSet<Capability> SUPPORTED_CAPABILITIES = EnumSet.allOf (Capability.class);
    /** Return null for an empty ILayerBank slot to model hosts that do so. */
    private static boolean returnNullForLayerItems;

    private static final class State
    {
        boolean playing;
        boolean recording;
        boolean launcherOverdub;
        boolean metronome;
        boolean metronomeTicks;
        boolean prerollMetronomeEnabled;
        boolean fillModeActive;
        boolean writingClipLauncherAutomation;
        boolean writingArrangerAutomation;
        int crossfade = 64;
        int tapTempoCount;
        double tempo = 120.0;
        double positionBeats;
        boolean tempoIndicated;
        int prerollMeasures;
        boolean effectTrackBankActive;
        int automationOverrideResetCount;
        AutomationMode automationWriteMode = AutomationMode.READ;
        final MixerModel.ParameterState metronomeVolume = new MixerModel.ParameterState ("Metronome Volume");
        final ArrayDeque<ScheduledTask> scheduled = new ArrayDeque<> ();
        final List<String> errors = new java.util.ArrayList<> ();
        // Monotonic virtual time for hardware-button hold semantics. This is
        // deliberately separate from TimeoutOptimizer's wall-clock calibration.
        long virtualTimeMillis;
        final List<Runnable> buttonTimers = new java.util.ArrayList<> ();
    }

    private record ScheduledTask (long delay, Runnable task) { }

    private VirtualPush1RuntimeTest () { }

    public static void main (final String [] args) throws Exception
    {
        // Protocol and device-contract checks are subtests of the same virtual
        // Push bench entry point; none opens a separate hardware/test path.
        VirtualPush1MidiBench.main (new String [0]);
        VirtualPush1DeviceTest.main (new String [0]);
        VirtualPush1DisplayLayoutTest.main (new String [0]);
        VirtualPush1ProtocolExhaustiveTest.main (new String [0]);
        VirtualPush1FirmwareVersionTest.main (new String [0]);
        VirtualPush1DisplayValueFormatterTest.main (new String [0]);
        VirtualPush1DisplayTextTest.main (new String [0]);

        lightsCreated = 0;
        lightsUpdated = 0;
        TRACK_BANK_OBSERVERS.clear ();
        virtualCursorDeviceEnabled = true;
        virtualCursorDeviceExpanded = false;
        virtualCursorDeviceParametersVisible = false;
        virtualCursorDevicePinned = false;
        virtualCursorDeviceWindowOpen = false;
        final State state = new State ();
        final BrowserModel browserModel = new BrowserModel ();
        final NewClipModel newClipModel = new NewClipModel ();
        newClipModel.setTrackExists (true);
        final MusicalModel musicalModel = new MusicalModel ();
        final MarkerModel markerModel = new MarkerModel ();
        final MixerModel mixerModel = new MixerModel ();
        final ClipModel clipModel = new ClipModel ();
        final MasterModel masterModel = new MasterModel ();
        final GrooveModel grooveModel = new GrooveModel ();
        final Scales [] scaleModel = new Scales [1];
        final IModel [] modelReference = new IModel [1];
        final VirtualPush1MidiBench midi = new VirtualPush1MidiBench ();
        final IHwSurfaceFactory hardware = surfaceFactory (midi, state);
        final IHost host = (IHost) Proxy.newProxyInstance (IHost.class.getClassLoader (),
            new Class<?> [] { IHost.class }, (proxy, method, callArgs) -> {
                switch (method.getName ())
                {
                    case "createSurfaceFactory": return hardware;
                    case "getName": return "Virtual Bitwig API 17";
                    case "supports":
                        // HostImpl has two overloads: all note attributes are supported,
                        // while DAW capabilities are advertised independently.
                        if (callArgs[0] instanceof NoteAttribute) return Boolean.TRUE;
                        if (callArgs[0] instanceof Capability capability)
                            return Boolean.valueOf (SUPPORTED_CAPABILITIES.contains (capability));
                        throw new AssertionError ("Unknown IHost.supports argument: " + callArgs[0]);
                    case "scheduleTask": state.scheduled.add (new ScheduledTask (((Number) callArgs[1]).longValue (), (Runnable) callArgs[0])); return null;
                    case "error":
                        if (state.errors.size () < 30)
                        {
                            String detail = "";
                            if (callArgs.length > 1 && callArgs[1] instanceof Throwable error)
                            {
                                final java.io.StringWriter trace = new java.io.StringWriter ();
                                error.printStackTrace (new java.io.PrintWriter (trace));
                                detail = ": " + trace;
                            }
                            state.errors.add (String.valueOf (callArgs[0]) + detail);
                        }
                        return null;
                    case "println": case "showNotification": case "releaseUsbDevices": return null;
                    case "getInstrumentMetadata": return List.of (deviceMetadata ("Virtual Instrument"));
                    case "getAudioEffectMetadata": return List.of (deviceMetadata ("Virtual Effect"));
                    default: return unmodeledApi17Call (proxy, method, callArgs);
                }
            });

        final ITransport transport = (ITransport) Proxy.newProxyInstance (ITransport.class.getClassLoader (),
            new Class<?> [] { ITransport.class }, (proxy, method, callArgs) -> {
                switch (method.getName ())
                {
                    case "play": state.playing = true; return null;
                    case "stop": case "stopAndRewind": state.playing = false; state.recording = false; return null;
                    case "isPlaying": return state.playing;
                    case "startRecording": state.recording = true; return null;
                    case "isRecording": return state.recording;
                    case "getQuartersPerMeasure": return 4;
                    case "isPrerollMetronomeEnabled": return state.prerollMetronomeEnabled;
                    case "togglePrerollMetronome": state.prerollMetronomeEnabled = !state.prerollMetronomeEnabled; return null;
                    case "getPrerollMeasures": return state.prerollMeasures;
                    case "setPrerollMeasures":
                        final int preroll = ((Number) callArgs[0]).intValue ();
                        if (preroll != 0 && preroll != 1 && preroll != 2 && preroll != 4)
                            throw new AssertionError ("Invalid Bitwig preroll measure value: " + preroll);
                        state.prerollMeasures = preroll;
                        return null;
                    case "setTempoIndication": state.tempoIndicated = (boolean) callArgs[0]; return null;
                    case "getBeatText": return "1.1.1";
                    case "getPositionText": return "00:00.000";
                    case "changePosition": state.positionBeats = Math.max (0.0, state.positionBeats + ((boolean) callArgs[0] ? 1.0 : -1.0) / ((boolean) callArgs[1] ? 4.0 : 1.0)); return null;
                    case "tapTempo": state.tapTempoCount++; return null;
                    case "getTempo": return state.tempo;
                    case "setTempo": state.tempo = Math.max (20.0, Math.min (999.0, ((Number) callArgs[0]).doubleValue ())); return null;
                    case "changeTempo": state.tempo = Math.max (20.0, Math.min (999.0, state.tempo + ((boolean) callArgs[0] ? 1.0 : -1.0) / ((boolean) callArgs[1] ? 10.0 : 1.0))); return null;
                    case "getCrossfade": return state.crossfade;
                    case "setCrossfade": state.crossfade = Math.max (0, Math.min (127, (int) callArgs[0])); return null;
                    case "getMetronomeVolumeParameter": return state.metronomeVolume.parameter;
                    case "isLauncherOverdub": return state.launcherOverdub;
                    case "toggleLauncherOverdub": state.launcherOverdub = !state.launcherOverdub; return null;
                    case "setLauncherOverdub": state.launcherOverdub = (boolean) callArgs[0]; return null;
                    case "isMetronomeOn": return state.metronome;
                    case "toggleMetronome": state.metronome = !state.metronome; return null;
                    case "setMetronome": state.metronome = (boolean) callArgs[0]; return null;
                    case "isMetronomeTicksOn": return state.metronomeTicks;
                    case "toggleMetronomeTicks": state.metronomeTicks = !state.metronomeTicks; return null;
                    case "setMetronomeTicks": state.metronomeTicks = (boolean) callArgs[0]; return null;
                    case "isWritingClipLauncherAutomation": return state.writingClipLauncherAutomation;
                    case "isWritingArrangerAutomation": return state.writingArrangerAutomation;
                    case "toggleWriteClipLauncherAutomation": state.writingClipLauncherAutomation = !state.writingClipLauncherAutomation; return null;
                    case "toggleWriteArrangerAutomation": state.writingArrangerAutomation = !state.writingArrangerAutomation; return null;
                    case "resetAutomationOverrides": state.automationOverrideResetCount++; return null;
                    case "getAutomationWriteModes": return AutomationMode.values ();
                    case "getAutomationWriteMode": return state.automationWriteMode;
                    case "setAutomationWriteMode": state.automationWriteMode = (AutomationMode) callArgs[0]; return null;
                    case "isFillModeActive": return state.fillModeActive;
                    case "setFillModeActive": state.fillModeActive = (boolean) callArgs[0]; return null;
                    case "toggleFillModeActive": state.fillModeActive = !state.fillModeActive; return null;
                    default: return unmodeledApi17Call (proxy, method, callArgs);
                }
            });

        final ISetupFactory factory = (ISetupFactory) Proxy.newProxyInstance (ISetupFactory.class.getClassLoader (),
            new Class<?> [] { ISetupFactory.class }, (proxy, method, callArgs) -> {
                switch (method.getName ())
                {
                    case "getArpeggiatorModes": return Arrays.asList (ArpeggiatorMode.values ());
                    case "createMidiAccess":
                        return Proxy.newProxyInstance (IMidiAccess.class.getClassLoader (),
                            new Class<?> [] { IMidiAccess.class }, (p, m, a) -> switch (m.getName ())
                            {
                                case "createOutput" -> midi.output ();
                                case "createInput" -> {
                                    require (a.length > 1 && a[1] instanceof String [] filters && Arrays.asList (filters).contains ("A0????"),
                                        "Push 1 MIDI input did not subscribe to polyphonic aftertouch (A0)");
                                    yield midi.input ();
                                }
                                default -> unmodeledApi17Call (p, m, a);
                            });
                    case "createModel":
                        final Object valueChanger = callArgs[2];
                        final Object colorManager = callArgs[1];
                        final Object scales = callArgs[3];
                        scaleModel[0] = (Scales) scales;
                        final ITrackBank trackBank = trackBankProxy (mixerModel);
                        final ISceneBank sceneBank = mixerModel.sceneBank ();
                        final IParameterBank parameterBank = parameterBankProxy ();
                        final ICursorDevice cursorDevice = cursorDeviceProxy (parameterBank, state);
                        final boolean [] mixerSections = { true, true, true, true, true, true };
                        final IMixer mixer = (IMixer) Proxy.newProxyInstance (IMixer.class.getClassLoader (),
                            new Class<?> [] { IMixer.class }, (mixerProxy, mixerMethod, mixerArgs) -> {
                                final String name = mixerMethod.getName ();
                                if (name.equals ("enableObservers") || name.equals ("disableObservers"))
                                    return null;
                                final String [] sectionNames = { "ClipLauncher", "Io", "CrossFade", "Device", "Meter", "Send" };
                                for (int section = 0; section < sectionNames.length; section++)
                                {
                                    if (name.equals ("is" + sectionNames[section] + "SectionVisible"))
                                        return mixerSections[section];
                                    final String toggleName = section == 5 ? "toggleSendsSectionVisibility"
                                        : "toggle" + sectionNames[section] + "SectionVisibility";
                                    if (name.equals (toggleName))
                                    {
                                        mixerSections[section] = !mixerSections[section];
                                        return null;
                                    }
                                }
                                return unmodeledApi17Call (mixerProxy, mixerMethod, mixerArgs);
                            });
                        final IModel model = (IModel) Proxy.newProxyInstance (IModel.class.getClassLoader (),
                            new Class<?> [] { IModel.class }, (p, m, a) -> switch (m.getName ())
                            {
                                case "getHost" -> host;
                                case "getTransport" -> transport;
                                case "getMixer" -> mixer;
                                case "getValueChanger" -> valueChanger;
                                case "getColorManager" -> colorManager;
                                case "getScales" -> scales;
                                case "getCurrentTrackBank", "getTrackBank", "getEffectTrackBank" -> trackBank;
                                case "isEffectTrackBankActive" -> state.effectTrackBankActive;
                                case "toggleCurrentTrackBank" -> { state.effectTrackBankActive = !state.effectTrackBankActive; yield null; }
                                case "hasRecordingState" -> state.recording || state.launcherOverdub;
                                case "addTrackBankObserver" -> {
                                    TRACK_BANK_OBSERVERS.add ((IValueObserver<ITrackBank>) a[0]);
                                    yield null;
                                }
                                case "removeTrackBankObserver" -> {
                                    TRACK_BANK_OBSERVERS.remove (a[0]);
                                    yield null;
                                }
                                case "getSceneBank" -> sceneBank;
                                case "getCursorDevice" -> cursorDevice;
                                case "getMarkerBank" -> markerModel.bank ();
                                case "getUserParameterBank" -> parameterBank;
                                case "getBrowser" -> browserModel.browser ();
                                case "getNoteClip" -> musicalModel.noteClip ();
                                case "canSelectedTrackHoldNotes" -> musicalModel.canHoldNotes ();
                                case "getArranger" -> masterModel.arranger ();
                                case "ensureClip" -> { musicalModel.noteClip (); yield null; }
                                case "getDrumDevice" -> musicalModel.drumDevice ();
                                case "getCursorTrack" -> newClipModel.cursorTrack ();
                                case "getCursorClip" -> clipModel.clip ();
                                case "getMasterTrack" -> masterModel.masterTrack ();
                                case "getGroove" -> grooveModel.groove ();
                                case "getProject" -> masterModel.project ();
                                case "getApplication" -> masterModel.application ();
                                case "createNoteClip" -> { newClipModel.createNoteClip (a); yield null; }
                                default -> unmodeledApi17Call (p, m, a);
                            });
                        modelReference[0] = model;
                        return model;
                    default: return unmodeledApi17Call (proxy, method, callArgs);
                }
            });

        final ISettingsUI global = settingsUI ();
        final ISettingsUI document = settingsUI ();
        final PushControllerSetup setup = new PushControllerSetup (host, factory, global, document);
        setup.init ();
        setup.startup ();
        require (trackBankProxy (mixerModel).getSceneBank ().getPageSize () == 8,
            "Virtual Bitwig track bank must expose its eight-slot clip-launcher page, not the 64-scene global bank");

        // Regression: an empty API layer slot may be represented by null.
        // A Push 1 second-row mute/solo action must ignore it rather than crash.
        final var startupModes = setup.getSurface ().getModeManager ();
        require (startupModes.get (Modes.DEVICE_LAYER) != null,
            "Device Layer mode was not registered for empty-slot regression coverage");
        startupModes.setActive (Modes.DEVICE_LAYER);
        final boolean previousCursorDeviceExists = cursorDeviceExists;
        cursorDeviceExists = true;
        returnNullForLayerItems = true;
        try
        {
            // Top-row selection and all distinct Push 1 second-row paths:
            // direct mute/solo, send-page scrolling and move-up.
            for (final int emptyLayerButton: new int [] {
                VirtualPush1Device.TOP_ROW_FIRST,
                VirtualPush1Device.BOTTOM_ROW_FIRST,
                VirtualPush1Device.BOTTOM_ROW_FIRST + 3,
                VirtualPush1Device.BOTTOM_ROW_FIRST + 4,
                VirtualPush1Device.BOTTOM_ROW_FIRST + 7
            })
                midi.device ().tapButton (emptyLayerButton);
        }
        finally
        {
            returnNullForLayerItems = false;
            cursorDeviceExists = previousCursorDeviceExists;
        }
        startupModes.setActive (Modes.TRACK);

        // Match DrivenByMoss AbstractHwButton's 300 ms long-press contract.
        // A short tap must never be upgraded to LONG after the release.
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        advanceButtonTime (state, 299);
        require (!midi.isBoundButtonLongPressed (VirtualPush1Device.SHIFT),
            "Push button entered LONG before the 300 ms threshold");
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        advanceButtonTime (state, 1);
        require (!midi.isBoundButtonLongPressed (VirtualPush1Device.SHIFT),
            "Released short tap was incorrectly delivered as a long press");

        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        advanceButtonTime (state, 299);
        require (!midi.isBoundButtonLongPressed (VirtualPush1Device.SHIFT),
            "Push button entered LONG before 300 ms");
        advanceButtonTime (state, 1);
        require (midi.isBoundButtonLongPressed (VirtualPush1Device.SHIFT),
            "Push button did not enter LONG at the 300 ms threshold");
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        require (!midi.isBoundButtonLongPressed (VirtualPush1Device.SHIFT),
            "Push button remained in LONG after release");

        final PushControlSurface surface = setup.getSurface ();
        final var modes = surface.getModeManager ();

        // Automation is a user-facing Push workflow, not merely an imported
        // upstream class. Exercise its real MIDI command, temporary settings
        // mode, mode selection, and non-destructive reset chord.
        require (modes.get (Modes.AUTOMATION) != null,
            "Automation selection mode was not registered");
        midi.device ().tapButton (VirtualPush1Device.AUTOMATION);
        require (state.writingArrangerAutomation,
            "Automation button did not toggle arranger automation writing");
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        midi.device ().tapButton (VirtualPush1Device.AUTOMATION);
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        require (state.writingClipLauncherAutomation,
            "Shift+Automation did not toggle clip-launcher automation writing");

        final int automationResetsBefore = state.automationOverrideResetCount;
        midi.device ().pressButton (VirtualPush1Device.DELETE);
        midi.device ().pressButton (VirtualPush1Device.AUTOMATION);
        midi.device ().releaseButton (VirtualPush1Device.AUTOMATION);
        midi.device ().releaseButton (VirtualPush1Device.DELETE);
        require (state.automationOverrideResetCount == automationResetsBefore + 1,
            "Delete+Automation did not reset automation overrides");

        midi.device ().pressButton (VirtualPush1Device.AUTOMATION);
        advanceButtonTime (state, 300);
        require (modes.isActive (Modes.AUTOMATION),
            "Long-press Automation did not open the automation settings mode");
        midi.device ().tapButton (VirtualPush1Device.TOP_ROW_FIRST);
        require (state.automationWriteMode == AutomationMode.TRIM_READ,
            "Automation settings row did not select the requested write mode");
        midi.device ().releaseButton (VirtualPush1Device.AUTOMATION);
        require (!modes.isActive (Modes.AUTOMATION),
            "Releasing the Automation long-press did not restore the previous mode");

        // Accent, record quantization and Groove are exercised through physical Push bindings.
        midi.device ().tapButton (VirtualPush1Device.ACCENT);
        require (setup.getSurface ().getConfiguration ().isAccentActive (), "Short Accent press did not enable fixed accent");
        midi.device ().tapButton (VirtualPush1Device.ACCENT);
        require (!setup.getSurface ().getConfiguration ().isAccentActive (), "Second Accent press did not disable fixed accent");
        midi.device ().pressButton (VirtualPush1Device.ACCENT);
        advanceButtonTime (state, 300);
        require (modes.isActive (Modes.ACCENT), "Long Accent press did not open Accent mode");
        midi.device ().releaseButton (VirtualPush1Device.ACCENT);
        require (!modes.isActive (Modes.ACCENT), "Accent long-press release did not restore previous mode");

        // Only encoder 8 has an Accent parameter. The seven empty positions
        // must be inert; the assigned encoder must stay within MIDI velocity
        // bounds and respond in both directions.
        modes.setActive (Modes.ACCENT);
        final var pushConfig = setup.getSurface ().getConfiguration ();
        final int accentBeforeEmptyEncoders = pushConfig.getFixedAccentValue ();
        for (int encoder = 0; encoder < 7; encoder++)
            midi.device ().turnEncoderBy (encoder, 1);
        require (pushConfig.getFixedAccentValue () == accentBeforeEmptyEncoders,
            "An unassigned Accent encoder changed fixed velocity");
        midi.device ().turnEncoderBy (7, -1);
        final int accentAfterDecrease = pushConfig.getFixedAccentValue ();
        require (accentAfterDecrease >= 1 && accentAfterDecrease < accentBeforeEmptyEncoders,
            "Accent encoder 8 did not decrease fixed velocity within [1,127]");
        for (int repeat = 0; repeat < 256; repeat++)
            midi.device ().turnEncoderBy (7, 1);
        require (pushConfig.getFixedAccentValue () == 127,
            "Accent velocity did not saturate at MIDI maximum 127");

        // Record quantization is displayed on the lower physical row of the
        // Push 1 Record mode. Exercise all five API-17 grid choices, then the
        // optional note-length control and its capability-off guard.
        modes.setActive (Modes.REC_ARM);
        final RecordQuantization [] recordGrids = RecordQuantization.values ();
        for (int grid = 0; grid < recordGrids.length; grid++)
        {
            midi.device ().tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST + grid);
            require (newClipModel.recordQuantization () == recordGrids[grid],
                "Record Quantize lower-row pad " + grid + " did not select " + recordGrids[grid]);
        }
        final boolean noteLengthBefore = newClipModel.isRecordQuantizationNoteLength ();
        midi.device ().tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST + 6);
        require (newClipModel.isRecordQuantizationNoteLength () != noteLengthBefore,
            "Record Quantize note-length toggle did not change its API-17 state");
        final boolean noteLengthSupportedValue = newClipModel.isRecordQuantizationNoteLength ();
        SUPPORTED_CAPABILITIES.remove (Capability.QUANTIZE_INPUT_NOTE_LENGTH);
        try
        {
            midi.device ().tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST + 6);
            require (newClipModel.isRecordQuantizationNoteLength () == noteLengthSupportedValue,
                "Unsupported Record Quantize note-length control invoked the host API");
        }
        finally
        {
            SUPPORTED_CAPABILITIES.add (Capability.QUANTIZE_INPUT_NOTE_LENGTH);
        }

        final int quantizeAmountBeforeUnsupportedInput = pushConfig.getQuantizeAmount ();
        SUPPORTED_CAPABILITIES.remove (Capability.QUANTIZE_AMOUNT);
        try
        {
            midi.device ().turnEncoderBy (7, 1);
            require (pushConfig.getQuantizeAmount () == quantizeAmountBeforeUnsupportedInput,
                "Unsupported Quantize Amount encoder changed the configuration");
        }
        finally
        {
            SUPPORTED_CAPABILITIES.add (Capability.QUANTIZE_AMOUNT);
        }
        modes.setActive (Modes.TRACK);

        modes.setActive (Modes.REC_ARM);
        require (modes.isActive (Modes.REC_ARM), "Record/Groove mode was not activated");
        modes.setTemporary (Modes.GROOVE);
        require (modes.isActive (Modes.GROOVE), "Groove mode was not activated temporarily");
        final int shuffleBefore = grooveModel.shuffleAmount.value;
        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (2, 1);
        require (grooveModel.shuffleAmount.value != shuffleBefore, "Groove encoder 3 did not edit shuffle amount");

        final int shuffleRateBefore = grooveModel.shuffleRate.value;
        final int accentAmountBefore = grooveModel.accentAmount.value;
        final int accentPhaseBefore = grooveModel.accentPhase.value;
        final int accentRateBefore = grooveModel.accentRate.value;
        midi.device ().turnEncoderBy (3, 1);
        midi.device ().turnEncoderBy (5, 1);
        midi.device ().turnEncoderBy (6, 1);
        midi.device ().turnEncoderBy (7, 1);
        require (grooveModel.shuffleRate.value != shuffleRateBefore,
            "Groove encoder 4 did not edit shuffle rate");
        require (grooveModel.accentAmount.value != accentAmountBefore,
            "Groove encoder 6 did not edit accent amount");
        require (grooveModel.accentPhase.value != accentPhaseBefore,
            "Groove encoder 7 did not edit accent phase");
        require (grooveModel.accentRate.value != accentRateBefore,
            "Groove encoder 8 did not edit accent rate");
        modes.get (Modes.GROOVE).onButton (0, 0, ButtonEvent.UP);
        require (grooveModel.enabled.value > 0, "Groove top-row action did not enable Groove");
        midi.device ().pressButton (VirtualPush1Device.DELETE);
        midi.device ().touchEncoder (2, true);
        midi.device ().touchEncoder (2, false);
        midi.device ().releaseButton (VirtualPush1Device.DELETE);
        require (grooveModel.shuffleAmount.value == 64, "Delete+Groove encoder touch did not reset shuffle amount");
        modes.setActive (Modes.TRACK);

        // Exercise the real PadGridImpl screen-coordinate transform. Its y=0
        // is the top display row, while physical MIDI note 36 is bottom-left.
        for (int y = 0; y < 8; y++)
            for (int x = 0; x < 8; x++)
            {
                final int physicalNote = 36 + (7 - y) * 8 + x;
                final int paletteIndex = 1 + y * 8 + x;
                surface.getPadGrid ().lightEx (x, y, paletteIndex);
                surface.getPadGrid ().sendState (physicalNote);
                require (midi.device ().getNoteLedValue (physicalNote, 0) == paletteIndex,
                    "Production PadGridImpl screen coordinate (" + x + "," + y
                        + ") did not address physical MIDI note " + physicalNote);
            }
        surface.getPadGrid ().forceFlush ();
        for (int note = 36; note <= 99; note++)
            surface.getPadGrid ().sendState (note);
        hardware.flush ();

        require (modes.get (Modes.TRACK) != null, "Track mode was not registered");
        require (modes.get (Modes.DEVICE_PARAMS) != null, "Device parameter mode was not registered");
        require (modes.get (Modes.BROWSER) != null, "Browser mode was not registered");
        require (modes.get (Modes.SESSION) != null, "Session mode was not registered");
        require (modes.get (Modes.NOTE) != null, "Note mode was not registered");

        // These are the production PushControllerSetup button commands, not
        // test doubles: MIDI CC -> IMidiInput binding -> IHwButton -> command.
        midi.device ().tapButton (VirtualPush1Device.DEVICE);
        require (modes.isActive (Modes.DEVICE_PARAMS), "Device CC did not activate DEVICE_PARAMS");
        midi.device ().tapButton (VirtualPush1Device.TRACK);
        require (modes.isActive (Modes.TRACK), "Track CC did not restore TRACK");

        // Relative encoders must update real API-17 parameters when a parameter
        // mode binds them, not only dispatch standalone ContinuousCommands.
        modes.setActive (Modes.VOLUME);
        final MixerModel.ParameterState volume = mixerModel.volume (0);
        final int volumeChanges = volume.changes;
        midi.device ().turnEncoderBy (0, 1);
        require (volume.changes == volumeChanges + 1 && volume.lastControl == 1,
            "Volume mode encoder did not update the bound track volume parameter; changes="
                + volume.changes + ", lastControl=" + volume.lastControl
                + ", active=" + modes.isActive (Modes.VOLUME)
                + ", encoderEvents=" + midi.getDispatchedEncoderEvents ());
        for (int encoder = 1; encoder < 8; encoder++)
        {
            final MixerModel.ParameterState channelVolume = mixerModel.volume (encoder);
            final int before = channelVolume.changes;
            midi.device ().turnEncoderBy (encoder, 1);
            require (channelVolume.changes == before + 1 && channelVolume.lastControl == 1,
                "Volume encoder " + (encoder + 1) + " did not target its corresponding track");
        }
        midi.device ().touchEncoder (0, true);
        require (volume.touched, "Volume encoder touch did not reach the bound parameter");
        midi.device ().touchEncoder (0, false);
        require (!volume.touched, "Volume parameter touch state did not release");
        volume.value = 91;
        midi.device ().pressButton (VirtualPush1Device.DELETE);
        midi.device ().touchEncoder (0, true);
        midi.device ().touchEncoder (0, false);
        midi.device ().releaseButton (VirtualPush1Device.DELETE);
        require (volume.value == 64, "Delete+encoder touch did not reset the bound volume parameter");
        modes.setActive (Modes.PAN);
        final MixerModel.ParameterState pan = mixerModel.pan (0);
        final int panChanges = pan.changes;
        midi.device ().turnEncoderBy (0, -1);
        require (pan.changes == panChanges + 1 && pan.lastControl == 127,
            "Pan mode encoder did not preserve the negative relative parameter delta");
        for (int encoder = 1; encoder < 8; encoder++)
        {
            final MixerModel.ParameterState channelPan = mixerModel.pan (encoder);
            final int before = channelPan.changes;
            midi.device ().turnEncoderBy (encoder, -1);
            require (channelPan.changes == before + 1 && channelPan.lastControl == 127,
                "Pan encoder " + (encoder + 1) + " did not target its corresponding track");
        }
        modes.setActive (Modes.SEND1);
        final MixerModel.ParameterState send = mixerModel.send (0, 0);
        final int sendChanges = send.changes;
        midi.device ().turnEncoderBy (0, 1);
        require (send.changes == sendChanges + 1 && send.lastControl == 1,
            "Send 1 mode encoder did not update the first track's send parameter");
        for (int encoder = 1; encoder < 8; encoder++)
        {
            final MixerModel.ParameterState channelSend = mixerModel.send (encoder, 0);
            final int before = channelSend.changes;
            midi.device ().turnEncoderBy (encoder, 1);
            require (channelSend.changes == before + 1 && channelSend.lastControl == 1,
                "Send 1 encoder " + (encoder + 1) + " did not target its corresponding track");
        }
        modes.setActive (Modes.TRACK);
        midi.device ().tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST);
        require (mixerModel.isMuted (0), "Track second-row button did not toggle the selected track mute state");
        midi.device ().tapButton (VirtualPush1Device.METRONOME);
        require (state.metronome, "Metronome CC did not enable the Bitwig transport metronome");
        midi.device ().tapButton (VirtualPush1Device.METRONOME);
        require (!state.metronome, "Second Metronome CC did not disable the transport metronome");
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        midi.device ().tapButton (VirtualPush1Device.METRONOME);
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        require (state.metronomeTicks && !state.metronome,
            "Shift+Metronome did not toggle metronome ticks independently of the metronome");

        // Footswitch 2 (CC69) is a configurable command; its default setting
        // is Sustain Pedal and emits a separate CC64 press/release pair.
        final int rawEventsBeforeFootswitch = midi.rawInputOutput ().size ();
        midi.device ().pressButton (VirtualPush1Device.FOOTSWITCH2);
        midi.device ().releaseButton (VirtualPush1Device.FOOTSWITCH2);
        final List<int []> rawFootswitchEvents = midi.rawInputOutput ();
        require (rawFootswitchEvents.size () == rawEventsBeforeFootswitch + 2
                && rawFootswitchEvents.get (rawEventsBeforeFootswitch)[0] == 0xB0
                && rawFootswitchEvents.get (rawEventsBeforeFootswitch)[1] == 64
                && rawFootswitchEvents.get (rawEventsBeforeFootswitch)[2] == 127
                && rawFootswitchEvents.get (rawEventsBeforeFootswitch + 1)[0] == 0xB0
                && rawFootswitchEvents.get (rawEventsBeforeFootswitch + 1)[1] == 64
                && rawFootswitchEvents.get (rawEventsBeforeFootswitch + 1)[2] == 0,
            "Footswitch 2 did not emit the configured Sustain Pedal CC64 press/release pair");

        // The pinned PushControllerSetup declares B040?? as the raw sustain
        // input filter. This bench records device ingress (it does not emulate
        // Bitwig's filter consumption); the CC64 event must not be duplicated
        // by the separate configurable Footswitch 2 command.
        final int rawEventsBeforeFootswitch1 = midi.rawInputOutput ().size ();
        final int deviceInputsBeforeFootswitch1 = midi.capturedDeviceInput ().size ();
        midi.device ().pressButton (VirtualPush1Device.FOOTSWITCH1);
        midi.device ().releaseButton (VirtualPush1Device.FOOTSWITCH1);
        final List<int []> rawFootswitch1Input = midi.capturedDeviceInput ();
        require (rawFootswitch1Input.size () == deviceInputsBeforeFootswitch1 + 2
                && rawFootswitch1Input.get (deviceInputsBeforeFootswitch1)[0] == 0xB0
                && rawFootswitch1Input.get (deviceInputsBeforeFootswitch1)[1] == 64
                && rawFootswitch1Input.get (deviceInputsBeforeFootswitch1)[2] == 127
                && rawFootswitch1Input.get (deviceInputsBeforeFootswitch1 + 1)[0] == 0xB0
                && rawFootswitch1Input.get (deviceInputsBeforeFootswitch1 + 1)[1] == 64
                && rawFootswitch1Input.get (deviceInputsBeforeFootswitch1 + 1)[2] == 0,
            "Footswitch 1 raw MIDI sustain CC64 press/release was not delivered");
        require (midi.rawInputOutput ().size () == rawEventsBeforeFootswitch1,
            "Footswitch 1 raw CC64 was duplicated by the Footswitch 2 command output");

        final int padEventsBeforePlayCC = midi.capturedPadInputEvents ().size ();
        midi.device ().tapButton (VirtualPush1Device.PLAY);
        require (state.playing, "Play CC did not update the Bitwig transport model");
        require (midi.capturedPadInputEvents ().size () == padEventsBeforePlayCC,
            "Play CC 85 was incorrectly dispatched as a pad Note event");
        setup.flush ();
        drainScheduled (state, 1);
        require (midi.device ().getCCLed (VirtualPush1Device.PLAY) == 4
                && midi.device ().getCCLedChannel (VirtualPush1Device.PLAY) == 0,
            "Play LED feedback missing or on the wrong MIDI channel: lightsCreated=" + lightsCreated
                + ", lightsUpdated=" + lightsUpdated + ", pendingTasks="
                + state.scheduled.stream ().map (ScheduledTask::delay).toList ()
                + ", errors=" + state.errors + ", captured="
                + midi.capturedOutput ().stream ().filter (m -> m.contains ("85") || m.contains ("sendCCEx")).toList ());
        midi.device ().tapButton (VirtualPush1Device.PLAY);
        require (!state.playing, "Second Play CC did not stop the Bitwig transport");
        setup.flush ();
        hardware.flush ();
        require (midi.device ().getCCLed (VirtualPush1Device.PLAY) == 1,
            "Play LED did not return to its dim idle state after transport stopped");
        midi.device ().tapButton (VirtualPush1Device.RECORD);
        require (state.recording, "Record CC did not start recording in the Bitwig model");
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        midi.device ().tapButton (VirtualPush1Device.RECORD);
        require (state.launcherOverdub, "Shift+Record CC did not toggle launcher overdub");
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);

        // Shift chord is delivered while both physical buttons remain down.
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        require (surface.isShiftPressed (), "Shift CC did not hold the production Shift state");
        midi.device ().pressButton (VirtualPush1Device.LEFT);
        require (surface.isShiftPressed (), "Shift state was lost while the navigation chord was held");
        midi.device ().releaseButton (VirtualPush1Device.LEFT);
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        require (!surface.isShiftPressed (), "Shift state did not clear after physical release");

        midi.device ().tapButton (VirtualPush1Device.VOLUME);
        require (modes.isActive (Modes.VOLUME), "Volume CC did not activate VOLUME mode");
        clipModel.setExists (true);
        midi.device ().tapButton (VirtualPush1Device.CLIP);
        require (modes.isActive (Modes.CLIP), "Clip CC did not activate CLIP mode");

        // Exercise the real Push 1 ClipMode against a stateful API-17 IClip.
        // The mode's encoder movement is intentionally rate-limited to eight
        // events; use a complete burst so every control is exercised.
        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (0, 1);
        require (clipModel.playStartChanges > 0,
            "Clip encoder 1 did not edit the play-range start");
        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (1, 1);
        require (clipModel.playEndChanges > 0,
            "Clip encoder 2 did not edit the play-range end");
        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (2, 1);
        require (clipModel.loopStartChanges > 0,
            "Clip encoder 3 did not edit the loop start");
        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (3, 1);
        require (clipModel.loopLengthChanges > 0,
            "Clip encoder 4 did not edit the loop length");

        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (4, 1);
        require (clipModel.loopEnabled,
            "Clip encoder 5 did not enable the loop");
        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (4, -1);
        require (!clipModel.loopEnabled,
            "Clip encoder 5 did not disable the loop");
        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (6, 1);
        require (clipModel.shuffleEnabled,
            "Clip encoder 7 did not enable shuffle");

        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (7, 1);
        require (clipModel.accentChanges > 0,
            "Clip encoder 8 did not edit clip accent");

        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        for (int repeat = 0; repeat < 8; repeat++)
            midi.device ().turnEncoderBy (0, 1);
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        require (clipModel.lastPlayStartSlow,
            "Shift+Clip encoder did not request fine play-start adjustment");

        midi.device ().tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST);
        require (clipModel.pinned,
            "Clip ROW2 first button did not toggle note-clip pinning when supported");

        clipModel.accent = 0.25;
        midi.device ().pressButton (VirtualPush1Device.DELETE);
        midi.device ().touchEncoder (7, true);
        midi.device ().touchEncoder (7, false);
        midi.device ().releaseButton (VirtualPush1Device.DELETE);
        require (clipModel.accentResetCount == 1,
            "Delete+Clip accent encoder touch did not reset clip accent");

        // The dedicated Push buttons use the same cursor clip API: DOUBLE
        // duplicates clip content, while QUANTIZE applies the configured
        // amount to note starts without changing clip length.
        midi.device ().tapButton (VirtualPush1Device.DOUBLE);
        require (clipModel.duplicateContentCount == 1,
            "Double button did not duplicate the selected clip content");
        midi.device ().tapButton (VirtualPush1Device.QUANTIZE);
        require (clipModel.quantizeCount == 1
                && Math.abs (clipModel.lastQuantizeAmount - setup.getSurface ().getConfiguration ().getQuantizeAmount () / 100.0) < 0.000001,
            "Quantize button did not apply the configured amount to the selected clip");

        // Clip color is a separate Push view, only opened from the Clip mode's
        // lower-right button; restore the note view before leaving Clip mode.
        midi.device ().tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST + 7);
        require (Views.COLOR.equals (surface.getViewManager ().getActiveID ()),
            "Clip ROW2 color action did not open the color-selection view");
        surface.getViewManager ().setActive (Views.PLAY);

        midi.device ().tapButton (VirtualPush1Device.CLIP);
        clipModel.setExists (false);
        require (!modes.isActive (Modes.CLIP), "Second Clip CC did not restore the previous mode");

        // Master mode is entered through the physical MASTER command and edits
        // the actual API-17 master-track/project parameters, not a local knob.
        midi.device ().tapButton (VirtualPush1Device.MASTER);
        require (modes.isActive (Modes.MASTER), "Master CC did not activate MASTER mode");
        final int masterVolumeChanges = masterModel.volume.changes;
        midi.device ().turnEncoderBy (0, 1);
        require (masterModel.volume.changes > masterVolumeChanges,
            "Master encoder 1 did not change master volume");
        final int masterPanChanges = masterModel.pan.changes;
        midi.device ().turnEncoderBy (1, 1);
        require (masterModel.pan.changes > masterPanChanges,
            "Master encoder 2 did not change master pan");
        final int cueVolumeChanges = masterModel.cueVolume.changes;
        midi.device ().turnEncoderBy (2, 1);
        require (masterModel.cueVolume.changes > cueVolumeChanges,
            "Master encoder 3 did not change cue volume when CUE_VOLUME is supported");
        final int cueMixChanges = masterModel.cueMix.changes;
        midi.device ().turnEncoderBy (3, 1);
        require (masterModel.cueMix.changes > cueMixChanges,
            "Master encoder 4 did not change cue mix when CUE_VOLUME is supported");

        midi.device ().touchEncoder (0, true);
        require (masterModel.volume.touched,
            "Master volume encoder touch did not reach the master track automation API");
        midi.device ().touchEncoder (0, false);
        require (!masterModel.volume.touched,
            "Master volume touch state did not release");

        masterModel.volume.value = 100;
        masterModel.pan.value = 100;
        masterModel.cueVolume.value = 100;
        masterModel.cueMix.value = 100;
        midi.device ().pressButton (VirtualPush1Device.DELETE);
        for (int encoder = 0; encoder < 4; encoder++)
        {
            midi.device ().touchEncoder (encoder, true);
            midi.device ().touchEncoder (encoder, false);
        }
        midi.device ().releaseButton (VirtualPush1Device.DELETE);
        require (masterModel.volume.value == 64 && masterModel.pan.value == 64
                && masterModel.cueVolume.value == 64 && masterModel.cueMix.value == 64,
            "Delete+Master encoder touch did not reset all supported master/cue parameters");

        final boolean engineBeforeMasterToggle = masterModel.engineActive;
        midi.device ().tapButton (VirtualPush1Device.TOP_ROW_FIRST + 4);
        require (masterModel.engineActive != engineBeforeMasterToggle,
            "Master ROW1 engine button did not toggle the Bitwig audio engine");
        midi.device ().tapButton (VirtualPush1Device.TOP_ROW_FIRST + 6);
        midi.device ().tapButton (VirtualPush1Device.TOP_ROW_FIRST + 7);
        require (masterModel.previousProjectCount == 1 && masterModel.nextProjectCount == 1,
            "Master ROW1 project navigation did not call previous/next project APIs");

        final boolean mutedBeforeMasterRow = masterModel.muted;
        final boolean soloBeforeMasterRow = masterModel.solo;
        midi.device ().tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST);
        require (masterModel.muted != mutedBeforeMasterRow || masterModel.solo != soloBeforeMasterRow,
            "Master ROW2 first button did not toggle the configured mute/solo state");
        midi.device ().tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST + 6);
        midi.device ().tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST + 7);
        require (masterModel.loadProjectCount == 1 && masterModel.saveProjectCount == 1,
            "Master ROW2 Load/Save actions did not call the Bitwig project API");

        // Construct a second MasterMode with CUE_VOLUME unavailable. Its cue
        // encoders must bind to EmptyParameter and never write unsupported host
        // state, while the supported mode above remains fully functional.
        SUPPORTED_CAPABILITIES.remove (Capability.CUE_VOLUME);
        final MasterMode noCueMode = new MasterMode (surface, modelReference[0], false);
        final int cueVolumeBeforeUnsupported = masterModel.cueVolume.changes;
        final int cueMixBeforeUnsupported = masterModel.cueMix.changes;
        noCueMode.onKnobValue (2, 1);
        noCueMode.onKnobValue (3, 1);
        require (masterModel.cueVolume.changes == cueVolumeBeforeUnsupported
                && masterModel.cueMix.changes == cueMixBeforeUnsupported,
            "Master mode wrote cue parameters when the host does not support CUE_VOLUME");
        SUPPORTED_CAPABILITIES.add (Capability.CUE_VOLUME);

        midi.device ().pressButton (VirtualPush1Device.RECORD);
        midi.device ().tapButton (VirtualPush1Device.TOP_ROW_FIRST);
        midi.device ().releaseButton (VirtualPush1Device.RECORD);
        require (masterModel.recArmed,
            "Record+Master ROW1 first button did not toggle master record-arm");

        midi.device ().tapButton (VirtualPush1Device.TRACK);
        require (modes.isActive (Modes.TRACK), "Track CC did not restore TRACK after CLIP");

        // Use a note-capable cursor track for both Note/Session view transitions.
        musicalModel.setCanHoldNotes (true);
        require (newClipModel.cursorTrack ().doesExist (), "Virtual cursor track should exist before Note/Session view selection");
        surface.getViewManager ().setActive (Views.PLAY);
        surface.getViewManager ().setPreferredView (newClipModel.cursorTrack ().getPosition (), Views.PLAY);
        midi.device ().tapButton (VirtualPush1Device.NOTE);
        require (Views.isNoteView (surface.getViewManager ().getActiveID ()), "Note CC did not select a note view");
        setup.flush ();
        drainScheduled (state, 1);
        hardware.flush ();
        final int noteContextLed = midi.device ().getCCLed (VirtualPush1Device.NOTE);
        final int sessionContextLed = midi.device ().getCCLed (VirtualPush1Device.SESSION);
        require (noteContextLed == 4 && sessionContextLed == 1,
            "Note/Session button LEDs do not reflect active Note context: Note=" + noteContextLed
                + " Session=" + sessionContextLed + " activeView=" + surface.getViewManager ().getActiveID ());
        // Same numeric identifier 85 exists in two MIDI families: a pad Note
        // must never invoke the Play CC command or light the Play button.
        final boolean playingBeforePad85 = state.playing;
        midi.device ().pressPad (6, 1, 100); // note 85
        midi.device ().releasePad (6, 1);
        require (state.playing == playingBeforePad85 && midi.device ().getCCLed (VirtualPush1Device.PLAY) == 1,
            "Pad Note 85 was cross-dispatched as Play CC 85");
        midi.device ().tapButton (VirtualPush1Device.SESSION);
        require (Views.isSessionView (surface.getViewManager ().getActiveID ()), "Session CC did not select a session view");
        setup.flush ();
        drainScheduled (state, 1);
        hardware.flush ();
        final int sessionActiveLed = midi.device ().getCCLed (VirtualPush1Device.SESSION);
        final int noteInactiveLed = midi.device ().getCCLed (VirtualPush1Device.NOTE);
        require (sessionActiveLed == 4 && noteInactiveLed == 1,
            "Note/Session button LEDs do not reflect active Session context: Note=" + noteInactiveLed
                + " Session=" + sessionActiveLed + " activeView=" + surface.getViewManager ().getActiveID ());
        midi.device ().tapButton (VirtualPush1Device.NOTE);
        require (Views.isNoteView (surface.getViewManager ().getActiveID ()),
            "Returning from Session did not restore a note view; active view="
                + surface.getViewManager ().getActiveID ());

        // Exercise real pad callbacks, poly-aftertouch, relative encoder,
        // touch-note, ribbon and pitchbend bindings against the active view/modes.
        midi.device ().pressPad (0, 0, 100);
        midi.device ().pressPadPressure (0, 0, 80);
        midi.device ().releasePad (0, 0);
        midi.device ().turnEncoderBy (0, 1);
        midi.device ().touchEncoder (0, true);
        midi.device ().touchEncoder (0, false);
        midi.device ().turnSmallEncoderBy (0, -1);
        midi.device ().touchSmallEncoder (1, true);
        midi.device ().touchSmallEncoder (1, false);
        midi.device ().touchRibbon (true);
        midi.device ().moveRibbon (8192);
        midi.device ().touchRibbon (false);
        require (midi.getDispatchedButtonEvents () > 10, "Virtual MIDI did not reach the production pad/button handlers");
        require (midi.getDispatchedEncoderEvents () >= 2, "Relative encoder MIDI did not reach production commands");
        require (midi.getDispatchedTouchEvents () >= 6, "Encoder/ribbon touch MIDI did not reach production commands");
        require (midi.getDispatchedPitchbendEvents () >= 1, "Ribbon pitchbend MIDI did not reach its production command");
        require (midi.capturedDeviceInput ().stream ().anyMatch (event -> event[0] == VirtualPush1Device.POLY_AFTERTOUCH),
            "Pad polyphonic aftertouch was not emitted");
        require (midi.getDispatchedAftertouchEvents () > 0,
            "Pad polyphonic aftertouch did not reach the production surface callback");

        // Verify that pressure is converted to note aftertouch in every live
        // note-playing view, using that view's own key mapping. This catches
        // omissions in the setup's per-view AftertouchViewCommand registration.
        final Views [] liveNoteViews = {
            Views.PLAY, Views.CHORDS, Views.CHORDS_2, Views.PIANO,
            Views.DRUM, Views.DRUM4, Views.DRUM8, Views.DRUM64
        };
        for (final Views liveView: liveNoteViews)
        {
            surface.getViewManager ().setActive (liveView);
            setup.flush ();
            drainScheduled (state, 1);
            hardware.flush ();
            final int pressureEventsBefore = midi.getDispatchedAftertouchEvents ();
            midi.device ().pressPad (0, 0, 100);
            midi.device ().pressPadPressure (0, 0, 80);
            midi.device ().releasePad (0, 0);
            require (midi.getDispatchedAftertouchEvents () == pressureEventsBefore + 1,
                "Pad pressure MIDI input was not delivered while " + liveView + " was active");
        }

        // Exercise every legal Push 1 pad velocity through the registered
        // production NOTE bindings. The callback receives velocity normalized
        // by the hardware layer; note-off must always arrive as velocity zero.
        final int firstPadEvent = midi.capturedPadInputEvents ().size ();
        for (int velocity = 1; velocity <= 127; velocity++)
        {
            midi.device ().pressPad (0, 0, velocity);
            midi.device ().releasePad (0, 0);
        }
        final List<VirtualPush1MidiBench.PadInputEvent> velocityEvents =
            midi.capturedPadInputEvents ().subList (firstPadEvent, midi.capturedPadInputEvents ().size ());
        require (velocityEvents.size () == 254,
            "Production pad binding did not receive all 127 velocity presses and releases: " + velocityEvents.size ());
        for (int velocity = 1; velocity <= 127; velocity++)
        {
            final VirtualPush1MidiBench.PadInputEvent press = velocityEvents.get ((velocity - 1) * 2);
            final VirtualPush1MidiBench.PadInputEvent release = velocityEvents.get ((velocity - 1) * 2 + 1);
            require (press.note () == 36 && press.event () == ButtonEvent.DOWN
                    && Math.abs (press.velocity () - velocity / 127.0) < 0.000000000001,
                "Production pad velocity was altered at value " + velocity + ": " + press);
            require (release.note () == 36 && release.event () == ButtonEvent.UP && release.velocity () == 0.0,
                "Production pad release was not normalized to zero after velocity " + velocity);
        }

        // Exhaust the full poly-aftertouch range through the same active
        // production view callback, including zero-pressure and maximum edges.
        final int aftertouchBeforeSweep = midi.getDispatchedAftertouchEvents ();
        midi.device ().pressPad (0, 0, 100);
        for (int pressure = 0; pressure <= 127; pressure++)
            midi.device ().pressPadPressure (0, 0, pressure);
        midi.device ().releasePad (0, 0);
        require (midi.getDispatchedAftertouchEvents () == aftertouchBeforeSweep + 128,
            "Production pad aftertouch callback did not receive every pressure value 0–127");
        require (midi.device ().getLcdRow (0).length () == 68,
            "Push 1 LCD feedback was not decoded into the virtual screen");
        for (int module = 0; module < Push1DisplayLayout.MODULE_COUNT; module++)
            require (midi.device ().getLcdModuleRow (0, module).length () == Push1DisplayLayout.MODULE_COLUMNS,
                "Production PushControllerSetup LCD output did not preserve physical module " + module);
        require (midi.capturedOutput ().stream ().anyMatch (message -> message.startsWith ("sendSysex ")),
            "Production setup did not emit any Push 1 SysEx feedback");
        final String defaultPadSensitivity = "F0 47 7F 15 5D 00 20 "
            + "00 00 0B 0E 00 00 0D 02 "
            + "00 00 00 01 04 0C 00 08 00 00 00 01 0D 04 0C 00 00 00 00 00 0E 0A 06 00 F7";
        require (midi.capturedOutput ().contains ("sendSysex [" + defaultPadSensitivity + "]"),
            "Push 1 default velocity curve and pad threshold were not sent as the expected firmware SysEx");
        require (midi.capturedOutput ().contains ("sendSysex [F0 47 7F 15 5C 00 01 00 F7]"),
            "Push 1 startup did not explicitly select polyphonic key aftertouch mode");

        // Session pads must launch the selected track/slot through the real
        // SessionView, while Scene Play pads launch and select their scene.
        // MIDI note 36 is the bottom-left pad, so SessionView maps it to
        // track 0, slot row 7 (the physical grid is vertically inverted).
        final MixerModel.SlotState sessionSlot = mixerModel.slot (0, 7);
        sessionSlot.hasContent = true;
        surface.getViewManager ().setActive (Views.SESSION);
        midi.device ().pressPad (0, 0, 100);
        midi.device ().releasePad (0, 0);
        require (sessionSlot.launches == 1 && sessionSlot.playing,
            "Session pad release did not launch the corresponding virtual clip slot");

        // Select+pad is a Push performance gesture: launch immediately on
        // pad-down, then do not launch a second time when the pad is released.
        final int launchesBeforeImmediate = sessionSlot.launches;
        final int immediateBefore = sessionSlot.immediateLaunches;
        midi.device ().pressButton (VirtualPush1Device.SELECT);
        midi.device ().pressPad (0, 0, 100);
        require (sessionSlot.immediateLaunches == immediateBefore + 1,
            "Select+Session pad did not launch the clip immediately on pad-down");
        midi.device ().releaseButton (VirtualPush1Device.SELECT);
        midi.device ().releasePad (0, 0);
        require (sessionSlot.launches == launchesBeforeImmediate
                && sessionSlot.immediateLaunches == immediateBefore + 1,
            "Select+Session pad release duplicated the immediate clip launch");

        // Named end-to-end musician journey: launch a Session clip, start the
        // transport, switch to Mixer control and change the selected track,
        // return to Session, stop that clip, then stop transport. Every input
        // enters through the virtual Push 1 MIDI device and production bindings.
        final MixerModel.ParameterState workflowVolume = mixerModel.volume (0);
        final int workflowVolumeChanges = workflowVolume.changes;
        midi.device ().tapButton (VirtualPush1Device.PLAY);
        require (state.playing, "Session performance workflow did not start Bitwig transport");
        modes.setActive (Modes.VOLUME);
        midi.device ().turnEncoderBy (0, 1);
        require (workflowVolume.changes == workflowVolumeChanges + 1
                && workflowVolume.lastControl == 1,
            "Session performance workflow did not change track volume through the Push encoder");
        surface.getViewManager ().setActive (Views.SESSION);
        setup.flush ();
        drainScheduled (state, 1);
        require (midi.device ().getLcdRow (0).length () == 68,
            "Returning to Session during the performance workflow did not refresh the Push LCD");
        midi.device ().pressButton (VirtualPush1Device.STOP);
        midi.device ().pressPad (0, 0, 100);
        midi.device ().releasePad (0, 0);
        midi.device ().releaseButton (VirtualPush1Device.STOP);
        require (!sessionSlot.playing && !mixerModel.isTrackPlaying (0),
            "Session performance workflow did not stop the launched clip on its track");
        midi.device ().tapButton (VirtualPush1Device.PLAY);
        require (!state.playing,
            "Session performance workflow did not stop the Bitwig transport");
        modes.setActive (Modes.TRACK);

        // Duplicate copies the selected source clip into the next empty slot;
        // Delete removes the addressed slot; Stop+pad stops only its track.
        final MixerModel.SlotState duplicateTarget = mixerModel.slot (0, 6);
        midi.device ().pressButton (VirtualPush1Device.DUPLICATE);
        require (surface.isPressed (ButtonID.DUPLICATE), "Duplicate button press did not remain held for the pad chord");
        midi.device ().pressPad (0, 0, 100);
        midi.device ().releasePad (0, 0);
        midi.device ().releaseButton (VirtualPush1Device.DUPLICATE);
        require (sessionSlot.hasContent, "Duplicate source clip unexpectedly disappeared");
        midi.device ().pressButton (VirtualPush1Device.DUPLICATE);
        require (surface.isPressed (ButtonID.DUPLICATE), "Second Duplicate button press did not remain held");
        midi.device ().pressPad (1, 0, 100);
        midi.device ().releasePad (1, 0);
        require (duplicateTarget.hasContent && duplicateTarget.pastes == 1,
            "Duplicate+pad did not paste the selected clip into the target slot; pastes="
                + duplicateTarget.pastes + ", totalPastes=" + mixerModel.totalPastes ()
                + ", content=" + duplicateTarget.hasContent + ", sourceContent=" + sessionSlot.hasContent
                + ", view=" + surface.getViewManager ().getActiveID ());
        midi.device ().releaseButton (VirtualPush1Device.DUPLICATE);
        midi.device ().pressButton (VirtualPush1Device.DELETE);
        midi.device ().pressPad (0, 0, 100);
        midi.device ().releasePad (0, 0);
        midi.device ().releaseButton (VirtualPush1Device.DELETE);
        require (!sessionSlot.hasContent && sessionSlot.removals == 1,
            "Delete+pad did not remove the selected Session clip");
        sessionSlot.hasContent = true;
        sessionSlot.playing = true;
        midi.device ().pressButton (VirtualPush1Device.STOP);
        midi.device ().pressPad (0, 0, 100);
        midi.device ().releasePad (0, 0);
        midi.device ().releaseButton (VirtualPush1Device.STOP);
        require (!sessionSlot.playing && !mixerModel.isTrackPlaying (0),
            "Stop+pad did not stop the corresponding track's clip");

        surface.getViewManager ().setActive (Views.SCENE_PLAY);
        midi.device ().pressPad (0, 0, 100);
        midi.device ().releasePad (0, 0);
        require (mixerModel.sceneLaunchCount (0) == 1 && mixerModel.selectedScene () == 0,
            "Scene Play pad did not launch and select the corresponding scene");
        surface.getViewManager ().setActive (Views.SESSION);
        sessionSlot.playing = true;
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        requireButtonMidiDelivery (midi, VirtualPush1Device.STOP, "Shift+Stop all Session clips");
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        require (!sessionSlot.playing, "Shift+Stop did not stop the playing Session clip");
        surface.getViewManager ().setActive (Views.PLAY);

        // Exercise arrows end-to-end in Device mode, where horizontal
        // navigation selects devices and vertical navigation scrolls scenes.
        requireButtonMidiDelivery (midi, VirtualPush1Device.DEVICE, "Device mode for arrows");
        require (modes.isActive (Modes.DEVICE_PARAMS), "Device mode was not active for arrow navigation");
        MODEL_ACTIONS.clear ();
        navigationContext = true;
        for (final int arrow: new int [] {
            VirtualPush1Device.LEFT, VirtualPush1Device.RIGHT,
            VirtualPush1Device.UP, VirtualPush1Device.DOWN })
            requireButtonMidiDelivery (midi, arrow, "Track arrow " + arrow);
        requireAction ("device.selectPreviousItem", "Left must select the previous device");
        requireAction ("device.selectNextItem", "Right must select the next device");
        requireAction ("scene.scrollBackwards", "Up must move one scene backwards");
        requireAction ("scene.scrollForwards", "Down must move one scene forwards");
        navigationContext = false;

        // Shift changes arrows from one item to one bank page.
        MODEL_ACTIONS.clear ();
        navigationContext = true;
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        for (final int arrow: new int [] {
            VirtualPush1Device.LEFT, VirtualPush1Device.RIGHT,
            VirtualPush1Device.UP, VirtualPush1Device.DOWN })
            requireButtonMidiDelivery (midi, arrow, "Shift arrow " + arrow);
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        requireAction ("cursorDevice.swapWithPrevious", "Shift+Left must swap the selected device with its previous sibling");
        requireAction ("cursorDevice.swapWithNext", "Shift+Right must swap the selected device with its next sibling");
        requireAction ("scene.selectPreviousPage", "Shift+Up must select the previous scene page");
        requireAction ("scene.selectNextPage", "Shift+Down must select the next scene page");

        // First/last device and scene boundaries must remain clamped while the
        // real Device mode arrow bindings are active.
        deviceIndex = 0;
        requireButtonMidiDelivery (midi, VirtualPush1Device.LEFT, "Device lower boundary");
        require (deviceIndex == 0, "Device navigation moved before the first device");
        deviceIndex = 15;
        requireButtonMidiDelivery (midi, VirtualPush1Device.RIGHT, "Device upper boundary");
        require (deviceIndex == 15, "Device navigation moved beyond the last device");
        sceneIndex = 0;
        requireButtonMidiDelivery (midi, VirtualPush1Device.UP, "Scene lower boundary");
        require (sceneIndex == 0, "Scene navigation moved before the first scene");
        sceneIndex = 15;
        requireButtonMidiDelivery (midi, VirtualPush1Device.DOWN, "Scene upper boundary");
        require (sceneIndex == 15, "Scene navigation moved beyond the last scene");
        navigationContext = false;

        // The same arrow controls must retain their intended behavior in the
        // Session view rather than launching clips or leaking into another mode.
        requireButtonMidiDelivery (midi, VirtualPush1Device.SESSION, "Session view");
        require (Views.isSessionView (surface.getViewManager ().getActiveID ()),
            "Session button did not activate Session view for directional navigation");
        // Exercise the configured Session mode as selected by the Session
        // button when scene/clip mode display is enabled.
        modes.setActive (Modes.SESSION);
        MODEL_ACTIONS.clear ();
        navigationContext = true;
        trackIndex = 4;
        for (final int arrow: new int [] {
            VirtualPush1Device.LEFT, VirtualPush1Device.RIGHT,
            VirtualPush1Device.UP, VirtualPush1Device.DOWN })
            requireButtonMidiDelivery (midi, arrow, "Session arrow " + arrow);
        requireAction ("track.selectPreviousItem", "Session Left must select the previous track");
        requireAction ("track.selectNextItem", "Session Right must select the next track");
        requireAction ("scene.scrollBackwards", "Session Up must move one scene backwards");
        requireAction ("scene.scrollForwards", "Session Down must move one scene forwards");

        // Shift+horizontal arrows page the Session track bank, not the
        // previously active Device mode's cursor.
        MODEL_ACTIONS.clear ();
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        requireButtonMidiDelivery (midi, VirtualPush1Device.LEFT, "Shift+Session Left");
        requireButtonMidiDelivery (midi, VirtualPush1Device.RIGHT, "Shift+Session Right");
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        requireAction ("track.selectPreviousPage", "Shift+Session Left must select the previous track page");
        requireAction ("track.selectNextPage", "Shift+Session Right must select the next track page");
        // In/Out keep one consistent direction across Browser, Device and
        // Session: In advances into the next bank page; Out returns to the
        // previous page. Check both the invoked API method and resulting cursor.
        trackIndex = 0;
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.IN, "Track page In");
        require (trackIndex == 8, "Session In must advance to the next track-bank page");
        requireAction ("track.selectNextPage", "Session In (CC 62) must call selectNextPage");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.OUT, "Track page Out");
        require (trackIndex == 0, "Session Out must return to the previous track-bank page");
        requireAction ("track.selectPreviousPage", "Session Out (CC 63) must call selectPreviousPage");

        // Scene Play is also a Session view alias in the pinned API-17 Views
        // contract. In/Out must page the track bank there just as in Session.
        surface.getViewManager ().setActive (Views.SCENE_PLAY);
        trackIndex = 0;
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.IN, "Scene Play page In");
        require (trackIndex == 8, "Scene Play In must advance to the next track-bank page");
        requireAction ("track.selectNextPage", "Scene Play In must use Session track paging");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.OUT, "Scene Play page Out");
        require (trackIndex == 0, "Scene Play Out must return to the previous track-bank page");
        requireAction ("track.selectPreviousPage", "Scene Play Out must use Session track paging");
        surface.getViewManager ().setActive (Views.SESSION);

        // The same direction contract must remain clamped at both ends.
        trackIndex = 0;
        requireButtonMidiDelivery (midi, VirtualPush1Device.OUT, "Track page lower boundary");
        require (trackIndex == 0, "Track bank moved before its first page");
        trackIndex = 15;
        requireButtonMidiDelivery (midi, VirtualPush1Device.IN, "Track page upper boundary");
        require (trackIndex == 15, "Track bank moved beyond its last page");
        sceneIndex = 0;
        requireButtonMidiDelivery (midi, VirtualPush1Device.UP, "Session scene lower boundary");
        require (sceneIndex == 0, "Session scene navigation moved before the first scene");
        sceneIndex = 15;
        requireButtonMidiDelivery (midi, VirtualPush1Device.DOWN, "Session scene upper boundary");
        require (sceneIndex == 15, "Session scene navigation moved beyond the last scene");
        navigationContext = false;

        // Device mode follows the native Ableton Push 1 row grammar:
        // ROW1 (CC20-27) selects devices/pages/chains; ROW2 (CC102-109)
        // contains the eight RGB device actions. This is intentionally tested
        // through real MIDI bindings, not direct mode-method calls.
        requireButtonMidiDelivery (midi, VirtualPush1Device.DEVICE, "Device mode");
        require (modes.isActive (Modes.DEVICE_PARAMS), "Device button did not activate Device mode");
        final DeviceParamsMode deviceParamsMode = (DeviceParamsMode) modes.get (Modes.DEVICE_PARAMS);
        require (deviceParamsMode.isShowDevices (), "Device mode must initially show device selectors");

        // The static-CC top row selects devices and must never emit blink IDs.
        cursorDeviceExists = true;
        virtualDeviceParametersExist = true;
        deviceIndex = 4;
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 2, "Ableton Device selector 3");
        requireAction ("device.select:2", "Top-row selector did not select device 3");
        setup.flush ();
        hardware.flush ();
        for (int i = 0; i < 8; i++)
        {
            final int row1Color = deviceParamsMode.getButtonColor (ButtonID.get (ButtonID.ROW1_1, i));
            final int row2Color = deviceParamsMode.getButtonColor (ButtonID.get (ButtonID.ROW2_1, i));
            require (midi.device ().getCCLedValue (VirtualPush1Device.TOP_ROW_FIRST + i, 0) == row1Color,
                "Device ROW1 CC LED output diverged from its context color at index " + i);
            require (midi.device ().getCCLedValue (VirtualPush1Device.BOTTOM_ROW_FIRST + i, 0) == row2Color,
                "Device ROW2 RGB-palette CC output diverged from its context color at index " + i);
        }

        // The RGB bottom row is the action row in Ableton's Push implementation.
        require (virtualCursorDeviceEnabled, "Virtual cursor device must start enabled");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST, "Ableton Device On action");
        requireAction ("cursorDevice.toggleEnabledState", "Bottom-row Device On action was not dispatched");
        require (!virtualCursorDeviceEnabled, "Bottom-row Device On action did not update API-17 enabled state");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST, "Ableton Device On restore");
        require (virtualCursorDeviceEnabled, "Second Device On action did not restore API-17 enabled state");

        require (!virtualCursorDeviceExpanded, "Virtual cursor device must start collapsed");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 2, "Ableton Device Expand action");
        requireAction ("cursorDevice.toggleExpanded", "Bottom-row Expand action was not dispatched");
        require (virtualCursorDeviceExpanded, "Bottom-row Expand action did not update API-17 expanded state");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 2, "Ableton Device Expand restore");
        require (!virtualCursorDeviceExpanded, "Second Expand action did not restore API-17 collapsed state");
        require (!virtualCursorDeviceWindowOpen, "Virtual cursor device window must start closed");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 6, "Ableton Device Window action");
        requireAction ("cursorDevice.toggleWindowOpen", "Bottom-row Window action was not dispatched");
        require (virtualCursorDeviceWindowOpen, "Bottom-row Window action did not update the API-17 device window state");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 6, "Ableton Device Window close action");
        require (!virtualCursorDeviceWindowOpen, "Second Window action did not close the API-17 device window");

        // Every Device action has a matching observable API-17 state. Exercise
        // the complete action row through production MIDI bindings, then toggle
        // each state back to its initial value to avoid contaminating later tests.
        require (virtualCursorDeviceEnabled, "Virtual cursor device must start enabled");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST, "Ableton Device On toggle");
        requireAction ("cursorDevice.toggleEnabledState", "Device On action did not reach API 17");
        require (!virtualCursorDeviceEnabled, "Device On action did not disable the cursor device");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST, "Ableton Device On restore");
        require (virtualCursorDeviceEnabled, "Second Device On action did not re-enable the cursor device");

        require (!virtualCursorDeviceParametersVisible, "Parameter section must start hidden in the virtual host");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 1, "Ableton Device Parameters toggle");
        requireAction ("cursorDevice.toggleParameterPageSectionVisible", "Parameters action did not reach API 17");
        require (virtualCursorDeviceParametersVisible, "Parameters action did not show the parameter section");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 1, "Ableton Device Parameters restore");
        require (!virtualCursorDeviceParametersVisible, "Second Parameters action did not hide the parameter section");

        require (!virtualCursorDeviceExpanded, "Virtual cursor device must start collapsed");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 2, "Ableton Device Expand toggle");
        requireAction ("cursorDevice.toggleExpanded", "Expand action did not reach API 17");
        require (virtualCursorDeviceExpanded, "Expand action did not expand the cursor device");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 2, "Ableton Device Expand restore");
        require (!virtualCursorDeviceExpanded, "Second Expand action did not collapse the cursor device");

        require (!virtualCursorDevicePinned, "Virtual cursor device must start unpinned");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 5, "Ableton Device Pin toggle");
        requireAction ("cursorDevice.togglePinned", "Pin action did not reach API 17");
        require (virtualCursorDevicePinned, "Pin action did not pin the cursor device");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 5, "Ableton Device Pin restore");
        require (!virtualCursorDevicePinned, "Second Pin action did not unpin the cursor device");

        // Banks switches between device selectors and parameter-page selectors;
        // the selector buttons remain on the physical top row in both contexts.
        deviceParamsMode.setShowDevices (false);
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 2, "Ableton parameter-page selector 3");
        requireAction ("parameterPage.selectPage:2", "Top-row selector did not select parameter page 3");
        deviceParamsMode.setShowDevices (true);

        // In/Out retains the upstream device-bank and parameter-page navigation.
        deviceIndex = 4;
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.IN, "Device In (CC 62)");
        requireAction ("device.selectNextItem", "In (CC 62) must select the next device");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.OUT, "Device Out (CC 63)");
        requireAction ("device.selectPreviousItem", "Out (CC 63) must select the previous device");

        // Parameter-page In/Out delegates to the upstream page-bank methods.
        deviceParamsMode.setShowDevices (false);
        parameterPageIndex = 2;
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.IN, "Parameter page In");
        requireAction ("parameterBank.selectNextPage", "In (CC 62) must use upstream next-page navigation");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.OUT, "Parameter page Out");
        requireAction ("parameterBank.selectPreviousPage", "Out (CC 63) must use upstream previous-page navigation");
        deviceParamsMode.setShowDevices (true);

        // Device Chains is an upstream submode: top row selects a chain and
        // bottom row remains the Device action row.
        virtualSlotChains = new String [] { "Chain 1", "Chain 2", "Chain 3", "Chain 4", "Chain 5", "Chain 6", "Chain 7", "Chain 8" };
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 3, "Ableton Device Chains action");
        require (modes.isActive (Modes.DEVICE_CHAINS), "Bottom-row Chains action did not activate Device Chains");

        // Exhaust every possible Push 1 slot-chain count (0..8), including
        // empty and full devices. The first row selects chains; the second
        // row remains the inherited Device action menu.
        final DeviceChainsMode deviceChainsMode = (DeviceChainsMode) modes.get (Modes.DEVICE_CHAINS);
        for (int chainCount = 0; chainCount <= 8; chainCount++)
        {
            virtualSlotChains = new String [chainCount];
            for (int chain = 0; chain < chainCount; chain++)
                virtualSlotChains[chain] = "Chain " + (chain + 1);

            for (int i = 0; i < 8; i++)
            {
                final int expected = i < chainCount
                    ? PushColorManager.PUSH1_COLOR_YELLOW_LO
                    : PushColorManager.PUSH1_COLOR_BLACK;
                require (deviceChainsMode.getButtonColor (ButtonID.get (ButtonID.ROW1_1, i)) == expected,
                    "Device Chains selector LED " + i + " incorrect for " + chainCount + " available chains");
            }
        }
        for (int i = 0; i < 8; i++)
            require (deviceChainsMode.getButtonColor (ButtonID.get (ButtonID.ROW2_1, i))
                    == deviceParamsMode.getButtonColor (ButtonID.get (ButtonID.ROW2_1, i)),
                "Device Chains mode changed inherited action-menu LED " + i);
        virtualSlotChains = new String [] { "Chain 1", "Chain 2", "Chain 3", "Chain 4", "Chain 5", "Chain 6", "Chain 7", "Chain 8" };
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 7, "Ableton Device Chain selector 8");
        requireAction ("device.selectSlotChain:Chain 8", "Top-row selector did not select chain 8");
        require (modes.isActive (Modes.DEVICE_PARAMS), "Selecting a chain did not return to Device parameters");

        // The API cursor moves into the selected FX slot. Its sibling-device
        // bank must then expose that slot's devices, not the parent track chain.
        drainScheduled (state, 73);
        require ("Slot Chain 8 child 0".equals (virtualDeviceBankNames[0]),
            "Selecting an FX slot did not refresh the cursor's sibling bank");
        MODEL_ACTIONS.clear ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.RIGHT, "Next device inside selected FX slot");
        requireAction ("device.selectNextItem", "Right did not navigate to the next device inside the selected FX slot");
        require (deviceIndex == 1 && "Slot Chain 8 child 1".equals (virtualDeviceBankNames[deviceIndex]),
            "Next-device navigation escaped the selected FX slot");
        requireButtonMidiDelivery (midi, VirtualPush1Device.LEFT, "Previous device inside selected FX slot");
        require (deviceIndex == 0, "Left did not return to the first device inside the selected FX slot");

        // Returning to Device mode must keep the real controller bindings active.
        requireButtonMidiDelivery (midi, VirtualPush1Device.DEVICE, "Re-enter Device mode");
        require (modes.isActive (Modes.DEVICE_PARAMS), "Device mode could not be re-entered");
        cursorDeviceExists = false;

        // Browser mode is exercised against a stateful API-17 IBrowser model:
        // filter columns, result list, content-type paging and selection state
        // all change in response to the real Push 1 MIDI bindings.
        browserModel.setActive (true);
        modes.setActive (Modes.BROWSER);
        final DeviceBrowserMode browserMode = (DeviceBrowserMode) modes.get (Modes.BROWSER);
        require (browserModel.isActive (), "Browser model did not enter the active state");

        // The shared framework mode must fail closed for stale or malformed
        // encoder indices instead of indexing its eight-element touch array.
        require (!browserMode.isKnobTouched (-1) && !browserMode.isKnobTouched (8),
            "Invalid Browser encoder indices were reported as touched");
        browserMode.setTouchedKnob (-1, true);
        browserMode.setTouchedKnob (8, true);
        browserMode.onKnobValue (-1, 1);
        browserMode.onKnobTouch (-1, true);
        browserMode.onKnobTouch (8, true);
        browserMode.onKnobTouch (-1, false);
        browserMode.onKnobTouch (8, false);
        require (!browserMode.isAnyKnobTouched (),
            "Invalid Browser encoder callbacks corrupted the valid touched-knob state");

        // A mode switch may swallow an encoder's physical release event. Its
        // ephemeral touch lock must be cleared on deactivation so a different
        // encoder can be used immediately after re-entering Browser mode.
        browserMode.onKnobTouch (0, true);
        require (browserMode.isKnobTouched (0), "Browser encoder touch did not latch before deactivation");
        modes.setActive (Modes.DEVICE_PARAMS);
        require (!browserMode.isAnyKnobTouched (),
            "Browser retained an encoder touch after mode deactivation");
        browserModel.setActive (true);
        modes.setActive (Modes.BROWSER);
        browserMode.onKnobTouch (1, true);
        require (browserMode.isKnobTouched (1),
            "Browser rejected a new encoder after returning with a stale touch state");
        browserMode.onKnobTouch (1, false);
        final String availableFilterLed = browserMode.getButtonColorID (ButtonID.ROW1_1);
        require (AbstractFeatureGroup.BUTTON_COLOR_ON.equals (availableFilterLed),
            "Existing Browser filter column did not advertise its top-row LED");
        require (de.mossgrabers.framework.featuregroup.AbstractMode.BUTTON_COLOR2_ON.equals (
                browserMode.getButtonColorID (ButtonID.ROW2_1)),
            "Browser bottom row must use the Push 1 RGB row color contract");
        setup.flush ();
        hardware.flush ();
        require (midi.device ().getCCLedValue (VirtualPush1Device.TOP_ROW_FIRST, 0)
                    == PushColorManager.PUSH1_COLOR_GREEN_LO,
            "Browser filter availability did not reach the static top-row CC LED");
        require (midi.device ().getCCLedValue (VirtualPush1Device.BOTTOM_ROW_FIRST, 0)
                    == PushColorManager.PUSH1_COLOR2_GREEN_LO,
            "Browser filter availability did not reach the RGB bottom-row CC LED");

        // Verify both row directions independently for every one of the
        // seven visible filter columns, not only the leftmost column.
        for (int column = 0; column < 7; column++)
        {
            browserModel.setFilterCursor (column, 8);
            requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + column, "Browser previous item column " + column);
            require (browserModel.filterCursor (column) == 7,
                "Browser top row did not move to the previous item in column " + column);
            requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + column, "Browser next item column " + column);
            require (browserModel.filterCursor (column) == 8,
                "Browser bottom row did not move to the next item in column " + column);
        }

        final int filterBefore = browserModel.filterCursor (0);
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST, "Browser previous filter item");
        require (browserModel.filterCursor (0) == filterBefore - 1,
            "Push 1 top row did not select the previous Browser filter item");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST, "Browser next filter item");
        require (browserModel.filterCursor (0) == filterBefore,
            "Push 1 bottom row did not select the next Browser filter item");

        // Encoder touch selects a filter column; eight relative detents pass
        // the production Browser mode's deliberate movement-rate limiter.
        midi.device ().touchEncoder (0, true);
        for (int i = 0; i < 8; i++)
            midi.device ().turnEncoderBy (0, 1);
        midi.device ().touchEncoder (0, false);
        require (browserModel.filterCursor (0) > filterBefore,
            "Touched Browser encoder did not change the selected filter item");

        // Exercise every filter encoder in both signed relative directions.
        for (int column = 0; column < 7; column++)
        {
            browserModel.setFilterCursor (column, 4);
            midi.device ().touchEncoder (column, true);
            for (int i = 0; i < 8; i++)
                midi.device ().turnEncoderBy (column, 1);
            final int positiveCursor = browserModel.filterCursor (column);
            require (positiveCursor > 4,
                "Positive relative turns did not advance Browser encoder " + column);
            for (int i = 0; i < 8; i++)
                midi.device ().turnEncoderBy (column, -1);
            require (browserModel.filterCursor (column) < positiveCursor,
                "Negative relative turns did not reverse Browser encoder " + column);
            midi.device ().touchEncoder (column, false);
        }

        // Delete+touch resets the touched filter only; Shift multiplies the
        // signed encoder movement through the production Browser mode.
        browserModel.setFilterCursor (3, 5);
        midi.device ().pressButton (VirtualPush1Device.DELETE);
        midi.device ().touchEncoder (3, true);
        require (browserModel.filterCursor (3) == 0,
            "Delete+touch did not reset the touched Browser filter column");
        midi.device ().releaseButton (VirtualPush1Device.DELETE);
        midi.device ().touchEncoder (3, false);
        browserModel.setFilterCursor (4, 4);
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        midi.device ().touchEncoder (4, true);
        for (int i = 0; i < 8; i++)
            midi.device ().turnEncoderBy (4, 1);
        midi.device ().touchEncoder (4, false);
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        require (browserModel.filterCursor (4) > 4,
            "Shift-modified Browser encoder movement did not advance the filter");

        final List<String> browserDisplayText = new java.util.ArrayList<> ();
        final ITextDisplay browserDisplay = (ITextDisplay) Proxy.newProxyInstance (
            ITextDisplay.class.getClassLoader (), new Class<?> [] { ITextDisplay.class },
            (proxy, method, displayArgs) -> {
                if (displayArgs != null)
                    for (final Object argument: displayArgs)
                        if (argument instanceof String text)
                            browserDisplayText.add (text);
                return method.getReturnType ().isInstance (proxy) ? proxy
                    : defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
        browserMode.updateDisplay1 (browserDisplay);
        require (browserDisplayText.stream ().anyMatch (text -> text.startsWith (String.valueOf (Push1Display.SELECT_ARROW))),
            "Browser selected-column marker was not composed for the Push 1 LCD: " + browserDisplayText);

        // The user-configurable Browser display mask changes which underlying
        // filter columns occupy the seven physical slots. Hidden columns must
        // not leak into the LCD or create a phantom horizontal page.
        final boolean [] browserDisplayFilter = surface.getConfiguration ().getBrowserDisplayFilter ();
        final boolean [] originalBrowserDisplayFilter = browserDisplayFilter.clone ();
        browserDisplayFilter[1] = false;
        browserDisplayFilter[4] = false;
        // Remove the previous encoder's selected-column marker so this
        // assertion tests the complete underlying column labels, not the
        // expected fixed-width ellipsis applied to a selected label.
        browserMode.resetFilterColumn ();
        browserDisplayText.clear ();
        browserMode.updateDisplay1 (browserDisplay);
        require (browserDisplayText.contains ("Filter 0") && browserDisplayText.contains ("Filter 2")
                && browserDisplayText.contains ("Filter 3") && browserDisplayText.contains ("Filter 5")
                && browserDisplayText.contains ("Filter 6") && browserDisplayText.contains ("Filter 7")
                && !browserDisplayText.contains ("Filter 1") && !browserDisplayText.contains ("Filter 4"),
            "Browser display mask did not map visible filter columns to physical LCD slots: " + browserDisplayText);
        require (!PageLeftCommand.hasNextBrowserColumn (browserModel.browser (), browserDisplayFilter),
            "Browser exposed a horizontal page when fewer than seven filter columns were visible");
        System.arraycopy (originalBrowserDisplayFilter, 0, browserDisplayFilter, 0, browserDisplayFilter.length);
        browserDisplayText.clear ();
        browserMode.updateDisplay1 (browserDisplay);

        // Real hosts can return fewer entries than the visible page size while
        // a filter is empty or a result set is being refreshed. The display
        // renderer must blank missing slots rather than indexing past the array.
        final IGraphicDisplay browserGraphicDisplay = (IGraphicDisplay) Proxy.newProxyInstance (
            IGraphicDisplay.class.getClassLoader (), new Class<?> [] { IGraphicDisplay.class },
            (proxy, method, displayArgs) -> defaultValue (method.getReturnType (), method.getGenericReturnType ()));
        browserModel.setInfoText ("");
        browserMode.updateDisplay1 (browserDisplay);
        browserMode.updateDisplay2 (browserGraphicDisplay);
        browserModel.setInfoText ("Insert device: Choose a category");
        browserModel.setFilterItemCount (2);
        midi.device ().touchEncoder (0, true);
        browserMode.updateDisplay1 (browserDisplay);
        browserMode.updateDisplay2 (browserGraphicDisplay);
        midi.device ().touchEncoder (0, false);
        browserModel.setResultItemCount (2);
        midi.device ().touchEncoder (7, true);
        browserMode.updateDisplay1 (browserDisplay);
        browserMode.updateDisplay2 (browserGraphicDisplay);
        browserModel.setResultItemCount (0);
        browserMode.updateDisplay1 (browserDisplay);
        browserMode.updateDisplay2 (browserGraphicDisplay);
        midi.device ().touchEncoder (7, false);
        browserModel.setFilterItemCount (16);
        browserModel.setResultItemCount (16);
        browserModel.setResultCursor (2);

        // Browser banks can transiently contain null or non-existing entries
        // during host refresh. Both text and graphic renderers must blank them.
        browserModel.setFilterItemNull (0, 0);
        browserModel.setFilterItemMissing (0, 1);
        midi.device ().touchEncoder (0, true);
        browserDisplayText.clear ();
        browserMode.updateDisplay1 (browserDisplay);
        browserMode.updateDisplay2 (browserGraphicDisplay);
        midi.device ().touchEncoder (0, false);
        require (!browserDisplayText.contains ("Category 0") && !browserDisplayText.contains ("Category 1"),
            "Browser renderer exposed null or non-existing filter entries: " + browserDisplayText);
        browserModel.clearFilterItemOverrides (0);

        // Shift+Left/Right pages browser content types; plain row buttons
        // navigate filter entries and results rather than the content tabs.
        final int contentBefore = browserModel.contentTypeIndex ();
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        requireButtonMidiDelivery (midi, VirtualPush1Device.LEFT, "Browser previous content type");
        require (browserModel.contentTypeIndex () == contentBefore - 1,
            "Shift+Left did not page to the previous Browser content type");
        requireButtonMidiDelivery (midi, VirtualPush1Device.RIGHT, "Browser next content type");
        require (browserModel.contentTypeIndex () == contentBefore,
            "Shift+Right did not page to the next Browser content type");
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);

        // Ableton Push 1 Browser IN/OUT shifts the seven-column display window
        // horizontally; it does not change the selected content type.
        final int inOutContentBefore = browserModel.contentTypeIndex ();
        final int inOutColumnBefore = browserModel.selectedColumnIndex ();
        require (PageLeftCommand.hasNextBrowserColumn (browserModel.browser (), surface.getConfiguration ().getBrowserDisplayFilter ()), "Browser IN should be available with eight filter columns");
        require (!PageLeftCommand.hasPreviousBrowserColumn (browserModel.browser (), surface.getConfiguration ().getBrowserDisplayFilter ()), "Browser OUT should start at the leftmost filter column");
        requireButtonMidiDelivery (midi, VirtualPush1Device.IN, "Browser In shifts columns right");
        require (browserModel.contentTypeIndex () == inOutContentBefore,
            "Browser IN must not change the selected content type");
        require (browserModel.selectedColumnIndex () == inOutColumnBefore + 1,
            "Browser IN did not advance the selected filter-column viewport anchor");
        require (PageLeftCommand.hasPreviousBrowserColumn (browserModel.browser (), surface.getConfiguration ().getBrowserDisplayFilter ()),
            "Browser OUT should become available after shifting right");
        browserDisplayText.clear ();
        browserMode.updateDisplay1 (browserDisplay);
        require (browserDisplayText.contains ("Filter 1") && browserDisplayText.contains ("Filter 7")
                && !browserDisplayText.contains ("Filter 0"),
            "Browser IN did not shift the visible filter-column window right: " + browserDisplayText);
        requireButtonMidiDelivery (midi, VirtualPush1Device.IN, "Browser In right boundary");
        require (!PageLeftCommand.hasNextBrowserColumn (browserModel.browser (), surface.getConfiguration ().getBrowserDisplayFilter ()),
            "Repeated Browser IN must remain bounded at the final visible window");
        browserDisplayText.clear ();
        browserMode.updateDisplay1 (browserDisplay);
        require (browserDisplayText.contains ("Filter 1") && browserDisplayText.contains ("Filter 7")
                && !browserDisplayText.contains ("Filter 0"),
            "Repeated Browser IN moved beyond the rightmost filter-column window: " + browserDisplayText);
        // The virtual host must model independent item-bank sizes. Exercise a
        // short bank through the real row-button binding, and retain an empty
        // bank for the subsequent left-edge interaction.
        browserModel.setFilterItemCount (1, 2);
        browserModel.setFilterCursor (1, 1);
        require (browserModel.browser ().getFilterColumn (1).getItems ().length == 2,
            "Browser model did not expose the configured short per-column bank");
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST, "Browser short-bank upper boundary");
        require (browserModel.filterCursor (1) == 0,
            "Browser row navigation did not clamp to the first item in a short bank");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST, "Browser short-bank lower boundary");
        require (browserModel.filterCursor (1) == 1,
            "Browser row navigation escaped the last item in a short bank");
        midi.device ().touchEncoder (1, true);
        browserMode.updateDisplay1 (browserDisplay);
        browserMode.updateDisplay2 (browserGraphicDisplay);
        midi.device ().touchEncoder (1, false);
        browserModel.setFilterItemCount (2, 9);
        require (browserModel.browser ().getFilterColumn (2).getItems ().length == 9,
            "Browser model did not expose an independently configured long per-column bank");
        browserModel.setFilterItemCount (0, 0);
        require (browserModel.browser ().getFilterColumn (0).getItems ().length == 0,
            "Browser model did not expose an empty per-column bank");
        requireButtonMidiDelivery (midi, VirtualPush1Device.OUT, "Browser Out shifts columns left");
        require (browserModel.contentTypeIndex () == inOutContentBefore,
            "Browser OUT must not change the selected content type");
        require (browserModel.selectedColumnIndex () == inOutColumnBefore,
            "Browser OUT did not restore the leftmost filter-column viewport anchor");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST, "Browser empty-bank row boundary");
        require (browserModel.filterCursor (0) == 0,
            "Browser row navigation must remain at zero for an empty filter bank");
        midi.device ().touchEncoder (0, true);
        browserMode.updateDisplay1 (browserDisplay);
        browserMode.updateDisplay2 (browserGraphicDisplay);
        midi.device ().touchEncoder (0, false);
        browserDisplayText.clear ();
        browserMode.updateDisplay1 (browserDisplay);
        browserMode.updateDisplay2 (browserGraphicDisplay);
        browserModel.setFilterItemCount (16);
        require (!PageLeftCommand.hasPreviousBrowserColumn (browserModel.browser (), surface.getConfiguration ().getBrowserDisplayFilter ()),
            "Browser OUT should return to the leftmost filter column");
        browserMode.resetFilterColumn ();
        browserDisplayText.clear ();
        browserMode.updateDisplay1 (browserDisplay);
        require (browserDisplayText.contains ("Filter 0") && browserDisplayText.contains ("Filter 6")
                && !browserDisplayText.contains ("Filter 7"),
            "Browser OUT did not restore the leftmost filter-column window: " + browserDisplayText);

        // A stale Browser model may acknowledge a navigation request without
        // changing its selected column. Both directions must fail closed
        // instead of spinning forever on the controller callback thread.
        browserModel.setSelectedColumnIndex (0);
        browserModel.setFilterColumnSelectionFrozen (true);
        final Throwable [] stalledNextFailure = { null };
        final Thread stalledBrowserNext = new Thread (() -> {
            try
            {
                PageLeftCommand.moveBrowserColumn (browserModel.browser (), surface.getConfiguration ().getBrowserDisplayFilter (), true);
            }
            catch (final Throwable failure)
            {
                stalledNextFailure[0] = failure;
            }
        });
        stalledBrowserNext.setDaemon (true);
        stalledBrowserNext.start ();
        stalledBrowserNext.join (1000);
        require (!stalledBrowserNext.isAlive (),
            "Browser IN did not terminate when the host selection stopped advancing");
        require (stalledNextFailure[0] == null,
            "Browser IN failed instead of safely stopping on a stale selection: " + stalledNextFailure[0]);
        require (browserModel.selectedColumnIndex () == 0,
            "Browser IN changed selection despite the host making no progress");

        browserModel.setSelectedColumnIndex (7);
        final Throwable [] stalledPreviousFailure = { null };
        final Thread stalledBrowserPrevious = new Thread (() -> {
            try
            {
                PageLeftCommand.moveBrowserColumn (browserModel.browser (), surface.getConfiguration ().getBrowserDisplayFilter (), false);
            }
            catch (final Throwable failure)
            {
                stalledPreviousFailure[0] = failure;
            }
        });
        stalledBrowserPrevious.setDaemon (true);
        stalledBrowserPrevious.start ();
        stalledBrowserPrevious.join (1000);
        require (!stalledBrowserPrevious.isAlive (),
            "Browser OUT did not terminate when the host selection stopped advancing");
        require (stalledPreviousFailure[0] == null,
            "Browser OUT failed instead of safely stopping on a stale selection: " + stalledPreviousFailure[0]);
        require (browserModel.selectedColumnIndex () == 7,
            "Browser OUT changed selection despite the host making no progress");
        browserModel.setFilterColumnSelectionFrozen (false);
        browserModel.setSelectedColumnIndex (0);

        final int resultBefore = browserModel.resultCursor ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 7, "Browser previous result");
        require (browserModel.resultCursor () == Math.max (0, resultBefore - 1),
            "Push 1 top-row result button did not select the previous result");
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 7, "Browser next result");
        require (browserModel.resultCursor () == resultBefore,
            "Push 1 bottom-row result button did not select the next result");

        // Encoder 8 is the preset/result bank. Exercise both signed relative
        // directions through the production touch/value callbacks.
        browserModel.setResultCursor (5);
        midi.device ().touchEncoder (7, true);
        for (int i = 0; i < 8; i++)
            midi.device ().turnEncoderBy (7, 1);
        final int positiveResultCursor = browserModel.resultCursor ();
        require (positiveResultCursor > 5,
            "Positive relative turns did not advance the Browser preset/result encoder");
        for (int i = 0; i < 8; i++)
            midi.device ().turnEncoderBy (7, -1);
        require (browserModel.resultCursor () < positiveResultCursor,
            "Negative relative turns did not reverse the Browser preset/result encoder");
        midi.device ().touchEncoder (7, false);

        // Result banks may shrink while the Browser is open. The virtual host
        // must clamp row and encoder navigation to the actual bank, including
        // the zero-result case, rather than a hard-coded 16-item page.
        browserModel.setResultItemCount (2);
        browserModel.setResultCursor (1);
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 7, "Browser short-result upper boundary");
        require (browserModel.resultCursor () == 1,
            "Browser result row advanced beyond a short result bank");
        midi.device ().touchEncoder (7, true);
        for (int i = 0; i < 8; i++)
            midi.device ().turnEncoderBy (7, 1);
        require (browserModel.resultCursor () == 1,
            "Browser result encoder advanced beyond a short result bank");
        for (int i = 0; i < 8; i++)
            midi.device ().turnEncoderBy (7, -1);
        require (browserModel.resultCursor () == 0,
            "Browser result encoder did not reach the first short-bank item");
        midi.device ().touchEncoder (7, false);
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 7, "Browser short-result lower boundary");
        require (browserModel.resultCursor () == 0,
            "Browser result row moved below the first short-bank item");

        browserModel.setResultItemCount (0);
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 7, "Browser empty-result lower boundary");
        midi.device ().touchEncoder (7, true);
        for (int i = 0; i < 8; i++)
            midi.device ().turnEncoderBy (7, 1);
        require (browserModel.resultCursor () == 0,
            "Browser result navigation moved when the result bank was empty");
        midi.device ().touchEncoder (7, false);
        browserModel.setResultItemCount (16);
        browserModel.setResultCursor (2);

        // Navigation must clamp at the first/last filter and result entries.
        browserModel.setFilterCursor (0, 0);
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST, "Browser filter lower boundary");
        require (browserModel.filterCursor (0) == 0, "Browser filter cursor moved below its first item");
        browserModel.setFilterCursor (0, 15);
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST, "Browser filter upper boundary");
        require (browserModel.filterCursor (0) == 15, "Browser filter cursor moved beyond its last item");
        browserModel.setResultCursor (0);
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 7, "Browser result lower boundary");
        require (browserModel.resultCursor () == 0, "Browser result cursor moved below its first item");
        browserModel.setResultCursor (15);
        requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + 7, "Browser result upper boundary");
        require (browserModel.resultCursor () == 15, "Browser result cursor moved beyond its last item");

        // The API-17 note input exists before its optional Note Repeat service.
        // The production mode must tolerate absence and resolve the service if
        // Bitwig creates it after controller startup.
        require (midi.input ().getDefaultNoteInput () != null
                && midi.input ().getDefaultNoteInput ().getNoteRepeat () == null,
            "Virtual MIDI input should begin without the optional Note Repeat service");
        require (modes.get (Modes.REPEAT_NOTE) != null, "Note Repeat mode was not registered");
        modes.setActive (Modes.REPEAT_NOTE);
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 4, "Note Repeat latch without service");
        require (!midi.noteRepeat ().isLatchActive (),
            "Note Repeat attempted to mutate an unavailable service");
        midi.setNoteRepeatAvailable (true);
        require (midi.input ().getDefaultNoteInput ().getNoteRepeat () == midi.noteRepeat (),
            "Late-created Note Repeat service was not exposed by the MIDI input");
        // Display/LED refreshes must consume the cached optional service,
        // not query Bitwig's default note input repeatedly on the render path.
        final int noteInputQueriesBeforeDisplay = midi.getDefaultNoteInputQueries ();
        final Object noteRepeatMode = modes.get (Modes.REPEAT_NOTE);
        noteRepeatMode.getClass ().getMethod ("updateDisplay1", ITextDisplay.class)
            .invoke (noteRepeatMode, browserDisplay);
        noteRepeatMode.getClass ().getMethod ("updateDisplay2", IGraphicDisplay.class)
            .invoke (noteRepeatMode, browserGraphicDisplay);
        setup.flush ();
        hardware.flush ();
        require (midi.getDefaultNoteInputQueries () == noteInputQueriesBeforeDisplay,
            "Note Repeat display refresh performed redundant default-input service lookups");
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 4, "Note Repeat latch after service creation");
        require (midi.noteRepeat ().isLatchActive (), "Late-created Note Repeat service was not resolved by the active mode");
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 5, "Note Repeat pressure velocity");
        require (midi.noteRepeat ().usePressure (), "Note Repeat pressure-velocity state did not toggle");
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 6, "Note Repeat free running");
        require (midi.noteRepeat ().isFreeRunning (), "Note Repeat free-running state did not toggle");
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 7, "Note Repeat shuffle");
        require (midi.noteRepeat ().isShuffle (), "Note Repeat shuffle state did not toggle");
        final double initialRepeatPeriod = midi.noteRepeat ().getPeriod ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 1, "Note Repeat period selection");
        require (midi.noteRepeat ().getPeriod () != initialRepeatPeriod,
            "Note Repeat period configuration was not propagated to the late-created service");
        final double initialRepeatLength = midi.noteRepeat ().getNoteLength ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + 3, "Note Repeat length selection");
        require (midi.noteRepeat ().getNoteLength () != initialRepeatLength,
            "Note Repeat gate-length configuration was not propagated to the late-created service");
        final ArpeggiatorMode initialArpeggiatorMode = midi.noteRepeat ().getMode ();
        // NoteRepeatMode deliberately throttles encoder changes to SCROLL_RATE.
        for (int i = 0; i < 8; i++)
            midi.device ().turnEncoderBy (5, 1);
        require (midi.noteRepeat ().getMode () != initialArpeggiatorMode,
            "Note Repeat arpeggiator-mode configuration was not propagated to the late-created service");
        final int initialRepeatOctaves = midi.noteRepeat ().getOctaves ();
        for (int i = 0; i < 8; i++)
            midi.device ().turnEncoderBy (6, 1);
        require (midi.noteRepeat ().getOctaves () != initialRepeatOctaves,
            "Note Repeat octave configuration was not propagated to the late-created service");
        modes.setActive (Modes.TRACK);

        // The main Repeat command must bind to the optional API service even
        // when Bitwig creates that service after controller startup.
        require (!midi.noteRepeat ().isActive (), "Note Repeat should begin inactive");
        midi.device ().tapButton (VirtualPush1Device.REPEAT);
        require (midi.noteRepeat ().isActive (),
            "Repeat button changed configuration but did not activate the late-created Note Repeat service");
        midi.device ().tapButton (VirtualPush1Device.REPEAT);
        require (!midi.noteRepeat ().isActive (), "Repeat button did not deactivate the Note Repeat service");

        // Select+Repeat is the Push Fill Mode shortcut; it must affect the
        // transport, not toggle the Note Repeat service.
        midi.device ().pressButton (VirtualPush1Device.SELECT);
        midi.device ().pressButton (VirtualPush1Device.REPEAT);
        midi.device ().releaseButton (VirtualPush1Device.REPEAT);
        midi.device ().releaseButton (VirtualPush1Device.SELECT);
        require (state.fillModeActive, "Select+Repeat did not enable transport Fill Mode");
        require (!midi.noteRepeat ().isActive (), "Select+Repeat incorrectly toggled Note Repeat");
        midi.device ().pressButton (VirtualPush1Device.SELECT);
        midi.device ().pressButton (VirtualPush1Device.REPEAT);
        midi.device ().releaseButton (VirtualPush1Device.REPEAT);
        midi.device ().releaseButton (VirtualPush1Device.SELECT);
        require (!state.fillModeActive, "Select+Repeat did not disable transport Fill Mode");

        // The Push 1 New override must locate a free slot before stopping the
        // cursor track, stop only that track, and preserve the Shift+New
        // no-overdub behavior. The other track is deliberately playing.
        newClipModel.resetScenario ();
        newClipModel.setSlotAvailable (1, false);
        newClipModel.setSlotAvailable (2, false);
        newClipModel.setSlotAvailable (3, true);
        newClipModel.setTrackPlaying (true);
        requireButtonMidiDelivery (midi, VirtualPush1Device.NEW, "New clip with a free slot");
        require (newClipModel.createCount () == 1 && newClipModel.lastSlotIndex () == 3,
            "New did not create the clip in the first available slot at/after the selected slot");
        require (newClipModel.stopCount () == 1 && !newClipModel.isTrackPlaying (),
            "New did not stop the playing cursor track before creating its clip");
        require (newClipModel.isOtherTrackPlaying (),
            "New incorrectly stopped playback on another track");
        require (newClipModel.lastOverdub (),
            "Normal New did not enable overdub on the new note clip");

        newClipModel.resetScenario ();
        newClipModel.setTrackPlaying (false);
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        requireButtonMidiDelivery (midi, VirtualPush1Device.NEW, "Shift+New clip");
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        require (newClipModel.createCount () == 1 && !newClipModel.lastOverdub (),
            "Shift+New did not create a clip with overdub disabled");

        newClipModel.resetScenario ();
        newClipModel.setTrackPlaying (true);
        for (int slot = 0; slot < 8; slot++)
            newClipModel.setSlotAvailable (slot, false);
        requireButtonMidiDelivery (midi, VirtualPush1Device.NEW, "New with no free slot");
        require (newClipModel.createCount () == 0 && newClipModel.stopCount () == 0
                && newClipModel.isTrackPlaying (),
            "New with no free slot changed playback or created a clip");

        // Slot search wraps from the selected slot to the start of the page.
        newClipModel.resetScenario ();
        newClipModel.setSelectedSlot (6);
        for (int slot = 6; slot < 8; slot++)
            newClipModel.setSlotAvailable (slot, false);
        newClipModel.setSlotAvailable (0, true);
        for (int slot = 1; slot < 6; slot++)
            newClipModel.setSlotAvailable (slot, false);
        requireButtonMidiDelivery (midi, VirtualPush1Device.NEW, "New clip wrap-around search");
        require (newClipModel.createCount () == 1 && newClipModel.lastSlotIndex () == 0,
            "New did not wrap its free-slot search to the first slot");

        // A missing cursor track must leave playback untouched and must not
        // attempt to create a clip. Restore a real cursor track for view tests.
        newClipModel.resetScenario ();
        newClipModel.setTrackExists (false);
        newClipModel.setTrackPlaying (true);
        requireButtonMidiDelivery (midi, VirtualPush1Device.NEW, "New without cursor track");
        require (newClipModel.createCount () == 0 && newClipModel.stopCount () == 0
                && newClipModel.isTrackPlaying (),
            "New without a cursor track changed playback or created a clip");
        newClipModel.setTrackExists (true);

        // Fixed Length is deliberately aligned to the physical Push 1 rows:
        // ROW1 creates a temporary-length clip; ROW2 selects the persistent
        // default length. Exercise every one of the eight hardware positions.
        final var fixedConfiguration = setup.getSurface ().getConfiguration ();
        for (int lengthIndex = 0; lengthIndex < 8; lengthIndex++)
        {
            midi.device ().tapButton (VirtualPush1Device.FIXED_LENGTH);
            require (modes.isActive (Modes.FIXED),
                "Fixed Length button did not open the fixed-length menu");
            requireButtonMidiDelivery (midi, VirtualPush1Device.BOTTOM_ROW_FIRST + lengthIndex,
                "Fixed Length ROW2 selection " + lengthIndex);
            require (fixedConfiguration.getNewClipLength () == lengthIndex,
                "Fixed Length ROW2 selected the wrong persistent clip length at index " + lengthIndex);
            require (!modes.isActive (Modes.FIXED),
                "Fixed Length ROW2 selection did not restore the previous mode");
        }

        // ROW1 creates a clip with its temporary duration, independently of
        // the persistent default selected on ROW2. At 4/4, the eight values
        // map to 1, 2, 4, 8, 16, 32, 64 and 128 quarter-note beats.
        fixedConfiguration.setNewClipLength (7);
        final int [] expectedFixedClipLengths = { 1, 2, 4, 8, 16, 32, 64, 128 };
        for (int lengthIndex = 0; lengthIndex < expectedFixedClipLengths.length; lengthIndex++)
        {
            newClipModel.resetScenario ();
            midi.device ().tapButton (VirtualPush1Device.FIXED_LENGTH);
            require (modes.isActive (Modes.FIXED),
                "Fixed Length button did not reopen the menu for ROW1 creation");
            requireButtonMidiDelivery (midi, VirtualPush1Device.TOP_ROW_FIRST + lengthIndex,
                "Fixed Length ROW1 temporary clip " + lengthIndex);
            require (newClipModel.createCount () == 1
                    && newClipModel.lastLength () == expectedFixedClipLengths[lengthIndex],
                "Fixed Length ROW1 created the wrong temporary duration at index " + lengthIndex
                    + ": expected " + expectedFixedClipLengths[lengthIndex]
                    + ", got " + newClipModel.lastLength ());
            require (fixedConfiguration.getNewClipLength () == 7,
                "Fixed Length ROW1 creation changed the persistent default clip length");
            require (!modes.isActive (Modes.FIXED),
                "Fixed Length ROW1 creation did not restore the previous mode");
        }
        modes.setActive (Modes.TRACK);

        // Stateful musical model: exercise the production note sequencer,
        // hybrid Drum view and 64-pad block mapping through Push 1 pad MIDI.
        musicalModel.setCanHoldNotes (true);
        final var viewManager = surface.getViewManager ();
        viewManager.setActive (Views.SEQUENCER);
        final SequencerView sequencerView = (SequencerView) viewManager.get (Views.SEQUENCER);
        sequencerView.updateNoteMapping ();
        drainScheduled (state, 6);
        sequencerView.updateControlSurface ();

        // An empty Bitwig clip adapter still exists as an API object. The
        // base sequencer renderer reads the current step once; PUSHdriver's
        // additional playhead overlay and page gesture must not read it again.
        final boolean wasPlaying = state.playing;
        state.playing = true;
        musicalModel.setClipExists (false);
        final int emptyDrawReads = musicalModel.currentStepReadCount ();
        sequencerView.drawGrid ();
        require (musicalModel.currentStepReadCount () == emptyDrawReads + 1,
            "Classic Sequencer queried the empty clip playhead more than once during grid rendering");
        final int emptyGestureReads = musicalModel.currentStepReadCount ();
        final java.lang.reflect.Method loopGesture = SequencerView.class.getDeclaredMethod ("handleLoopArea", int.class, int.class);
        loopGesture.setAccessible (true);
        loopGesture.invoke (sequencerView, 0, 127);
        loopGesture.invoke (sequencerView, 0, 0);
        require (musicalModel.currentStepReadCount () == emptyGestureReads,
            "Classic Sequencer queried the empty clip playhead during a page gesture");
        musicalModel.setClipExists (true);

        // Page selection must remain intact for both a normal tap and a
        // long-held single page pad. These go through physical MIDI bindings,
        // not a direct call to handleLoopArea.
        final double loopStartBeforePageSelection = musicalModel.noteClip ().getLoopStart ();
        final double loopLengthBeforePageSelection = musicalModel.noteClip ().getLoopLength ();
        midi.device ().pressPad (7, 3, 100);
        midi.device ().releasePad (7, 3);
        require (musicalModel.noteClip ().getEditPage () == 3,
            "Classic Sequencer single top-row tap no longer selects its clip page");
        require (musicalModel.noteClip ().getLoopStart () == loopStartBeforePageSelection
                && musicalModel.noteClip ().getLoopLength () == loopLengthBeforePageSelection,
            "Single-page selection unexpectedly changed the clip loop");

        midi.device ().pressPad (7, 4, 100);
        advanceButtonTime (state, 300);
        require (surface.getButton (ButtonID.get (ButtonID.PAD1, 60)).isLongPressed (),
            "Virtual single page pad did not enter the hardware long-press state");
        midi.device ().releasePad (7, 4);
        require (musicalModel.noteClip ().getEditPage () == 4,
            "Classic Sequencer long-held single top-row pad no longer selects its clip page");
        require (musicalModel.noteClip ().getLoopStart () == loopStartBeforePageSelection
                && musicalModel.noteClip ().getLoopLength () == loopLengthBeforePageSelection,
            "Long-held single-page selection unexpectedly changed the clip loop");

        // Regression: a top-row page pad held beyond the hardware long-press
        // threshold must still deliver its release. SequencerView must not
        // consume top-row pads in its note-area long-press handler, otherwise
        // the two-pad loop gesture never receives its final MIDI note-off.
        final double topRowPageLength = 8 * Resolution.getValueAt (sequencerView.getResolutionIndex ());
        midi.device ().pressPad (7, 2, 100);
        midi.device ().pressPad (7, 5, 100);
        advanceButtonTime (state, 300);
        require (surface.getButton (ButtonID.get (ButtonID.PAD1, 58)).isLongPressed ()
                && surface.getButton (ButtonID.get (ButtonID.PAD1, 61)).isLongPressed (),
            "Virtual top-row pads did not enter the hardware long-press state");
        midi.device ().releasePad (7, 2);
        midi.device ().releasePad (7, 5);
        require (Math.abs (musicalModel.noteClip ().getLoopStart () - 2 * topRowPageLength) < 0.000001,
            "Classic Sequencer lost the first top-row release after long press; loop start was "
                + musicalModel.noteClip ().getLoopStart ());
        require (Math.abs (musicalModel.noteClip ().getLoopLength () - 4 * topRowPageLength) < 0.000001,
            "Classic Sequencer did not apply the two-page loop after long press; loop length was "
                + musicalModel.noteClip ().getLoopLength ());
        state.playing = wasPlaying;

        // Physical MIDI pad taps must still create and remove a classic sequencer note.
        final int classicPadNote = sequencerView.getKeyManager ().map (3);
        final NotePosition classicPadPosition = new NotePosition (0, 1, classicPadNote);
        midi.device ().pressPad (3, 1, 100);
        midi.device ().releasePad (3, 1);
        require (musicalModel.noteClip ().getStep (classicPadPosition).getState () == StepState.START,
            "Classic Sequencer physical pad release did not create its note");
        midi.device ().pressPad (3, 1, 100);
        midi.device ().releasePad (3, 1);
        require (musicalModel.noteClip ().getStep (classicPadPosition).getState () == StepState.OFF,
            "Classic Sequencer physical pad tap did not toggle its note off");

        // Regression: the inherited long-press gesture used clip.getNumSteps()
        // (128) as a hardware row stride, which addressed pads outside the
        // 8x8 Push grid. Hold row 2/column 0 and release row 2/column 3; this
        // must create a four-step note duration without indexing off-grid.
        final int durationNote = sequencerView.getKeyManager ().map (2);
        final NotePosition durationPosition = new NotePosition (0, 0, durationNote);
        musicalModel.noteClip ().clearStep (durationPosition);
        final IHwButton durationSourcePad = surface.getButton (ButtonID.get (ButtonID.PAD1, 16));
        midi.device ().pressPad (2, 0, 100);
        durationSourcePad.trigger (ButtonEvent.LONG);
        require (durationSourcePad.isLongPressed (), "Virtual source pad did not enter the long-pressed state");
        midi.device ().pressPad (2, 3, 100);
        midi.device ().releasePad (2, 3);
        require (durationSourcePad.isConsumed (), "Sequencer did not consume the held source pad after the duration gesture");
        final double expectedRowDuration = 4 * Resolution.getValueAt (sequencerView.getResolutionIndex ());
        final double actualRowDuration = musicalModel.noteClip ().getStep (durationPosition).getDuration ();
        require (Math.abs (actualRowDuration - expectedRowDuration) < 0.000001,
            "Sequencer long-press duration gesture did not use the physical eight-column row offset: expected "
                + expectedRowDuration + ", actual " + actualRowDuration + ", state "
                + musicalModel.noteClip ().getStep (durationPosition).getState ());
        midi.device ().releasePad (2, 0);

        // The selected note and its continuation must keep the edit color even
        // when the playhead highlight is active on that same pad column.
        final IStepInfo classicContinuation = musicalModel.noteClip ().getStep (new NotePosition (0, 1, durationNote));
        require (classicContinuation.getState () == StepState.CONTINUE,
            "Virtual clip model did not expose the classic long-note continuation");
        final java.lang.reflect.Method classicStepColor = Class.forName (
            "de.mossgrabers.framework.view.sequencer.AbstractSequencerView").getDeclaredMethod (
                "getStepColor", IStepInfo.class, boolean.class, int.class, int.class, int.class, int.class, List.class);
        classicStepColor.setAccessible (true);
        final String classicSelectedColor = (String) classicStepColor.invoke (
            sequencerView, classicContinuation, true, 0, 1, 1, durationNote, List.of (durationPosition));
        require ("COLOR_STEP_SELECTED".equals (classicSelectedColor),
            "Classic Sequencer playhead hid the selected long-note continuation color; state="
                + classicContinuation.getState () + ", color=" + classicSelectedColor);

        final java.lang.reflect.Method continuationSelection = Class.forName (
            "de.mossgrabers.framework.view.sequencer.AbstractSequencerView").getDeclaredMethod (
                "isEditOrContinuation", int.class, int.class, int.class, List.class);
        continuationSelection.setAccessible (true);
        require ((boolean) continuationSelection.invoke (
                sequencerView, 0, 1, durationNote, List.of (durationPosition)),
            "Classic Sequencer did not recognize the selected long-note continuation");
        require (!(boolean) continuationSelection.invoke (
                sequencerView, 0, 1, durationNote + 1, List.of (durationPosition)),
            "Classic Sequencer incorrectly highlighted a neighboring MIDI note");

        // Physical In/Out MIDI controls must use the same forward/backward
        // direction as Browser and Device, not their screen-side button position.
        musicalModel.setEditPage (3);
        midi.device ().tapButton (VirtualPush1Device.IN);
        require (musicalModel.editPage () == 4 && musicalModel.pageForwardCount () == 1,
            "Sequencer In (CC 62) must advance to the next clip page");
        midi.device ().tapButton (VirtualPush1Device.OUT);
        require (musicalModel.editPage () == 3 && musicalModel.pageBackCount () == 1,
            "Sequencer Out (CC 63) must return to the previous clip page");
        musicalModel.setEditPage (0);
        sequencerView.onLeft (ButtonEvent.DOWN);
        require (musicalModel.editPage () == 0, "Sequencer clip page moved before its first page");
        musicalModel.setEditPage (7);
        sequencerView.onRight (ButtonEvent.DOWN);
        require (musicalModel.editPage () == 7, "Sequencer clip page moved beyond its last page");
        sequencerView.setResolutionIndex (4);
        require (Math.abs (musicalModel.stepLength () - Resolution.values ()[4].getValue ()) < 0.000001,
            "Sequencer resolution selection did not update the clip step length");

        // Exercise the production DrivenByMoss Poly Sequencer interaction:
        // lower pads select/perform notes, upper pads toggle complete steps,
        // and the Push long-note continuation feedback remains intact.
        viewManager.setActive (Views.POLY_SEQUENCER);
        final PolySequencerView polySequencerView = (PolySequencerView) viewManager.get (Views.POLY_SEQUENCER);
        scaleModel[0].setChromatic (true);
        scaleModel[0].setScaleOffsetByName ("C");
        polySequencerView.updateNoteMapping ();
        drainScheduled (state, 6);
        polySequencerView.updateControlSurface ();

        // The Poly Sequencer uses all 64 pads for its note/step matrix, so
        // clip-page navigation belongs to Push 1's physical In/Out controls.
        musicalModel.setEditPage (3);
        final int polyPageForwardBefore = musicalModel.pageForwardCount ();
        final int polyPageBackBefore = musicalModel.pageBackCount ();
        midi.device ().tapButton (VirtualPush1Device.IN);
        require (musicalModel.editPage () == 4 && musicalModel.pageForwardCount () == polyPageForwardBefore + 1,
            "Push 1 In did not advance the active Poly Sequencer clip page; page="
                + musicalModel.editPage () + ", forwards=" + musicalModel.pageForwardCount ()
                + ", mode=" + modes.getActiveID () + ", view=" + viewManager.getActiveID ()
                + ", activeViewClass=" + (viewManager.getActive () == null ? "null" : viewManager.getActive ().getClass ().getName ()));
        midi.device ().tapButton (VirtualPush1Device.OUT);
        require (musicalModel.editPage () == 3 && musicalModel.pageBackCount () == polyPageBackBefore + 1,
            "Push 1 Out did not return the active Poly Sequencer clip page");

        final ITrack rootTrack = newClipModel.cursorTrack ();
        final int mappedRoot = polySequencerView.getKeyManager ().map (36);
        require (mappedRoot >= 0 && Math.floorMod (mappedRoot, 12) == scaleModel[0].getScaleOffset (),
            "Poly Sequencer lower grid did not map its root note from the active Scale");

        // Poly's documented note-selection workflow is persistent: SELECT+pad
        // adds/removes a pitch without forwarding a note to Bitwig; ordinary
        // note releases do not clear the programming selection.
        final java.lang.reflect.Field polyNoteMemoryField = AbstractPolySequencerView.class.getDeclaredField ("noteMemory");
        polyNoteMemoryField.setAccessible (true);
        @SuppressWarnings ("unchecked")
        final java.util.Map<Integer, Integer> polyNoteMemory =
            (java.util.Map<Integer, Integer>) polyNoteMemoryField.get (polySequencerView);
        polyNoteMemory.clear ();
        final int originalRootTranslation = setup.getSurface ().getKeyTranslationTable ()[36];
        require (originalRootTranslation >= 0, "Poly lower keyboard note mapping was not initialized");
        midi.device ().pressButton (VirtualPush1Device.SELECT);
        require (setup.getSurface ().getKeyTranslationTable ()[36] == -1,
            "Poly SELECT did not suppress lower-grid MIDI note output");
        polySequencerView.onGridNote (36, 100);
        polySequencerView.onGridNote (36, 0);
        require (polyNoteMemory.containsKey (Integer.valueOf (mappedRoot)),
            "Poly SELECT+pad did not add the mapped note to programming selection");
        require (!polySequencerView.getKeyManager ().isKeyPressed (mappedRoot),
            "Poly SELECT+pad incorrectly marked a note as sounding");
        midi.device ().releaseButton (VirtualPush1Device.SELECT);
        require (setup.getSurface ().getKeyTranslationTable ()[36] == originalRootTranslation,
            "Poly SELECT release did not restore lower-grid MIDI note output");

        final int originalSecondTranslation = setup.getSurface ().getKeyTranslationTable ()[37];
        midi.device ().pressButton (VirtualPush1Device.SELECT);
        polySequencerView.onGridNote (37, 100);
        midi.device ().releaseButton (VirtualPush1Device.SELECT);
        require (setup.getSurface ().getKeyTranslationTable ()[37] == -1,
            "Poly re-enabled a Select-only pad before its matching note-off");
        polySequencerView.onGridNote (37, 0);
        require (setup.getSurface ().getKeyTranslationTable ()[37] == originalSecondTranslation,
            "Poly did not restore a Select-only pad mapping after its release");

        midi.device ().pressButton (VirtualPush1Device.SELECT);
        polySequencerView.onGridNote (36, 100);
        polySequencerView.onGridNote (36, 0);
        midi.device ().releaseButton (VirtualPush1Device.SELECT);
        require (!polyNoteMemory.containsKey (Integer.valueOf (mappedRoot)),
            "Poly SELECT+pad did not remove an already selected note");

        final int mappedSecondNote = polySequencerView.getKeyManager ().map (37);
        polySequencerView.onGridNote (36, 100);
        polySequencerView.onGridNote (36, 0);
        final java.lang.reflect.Field lastPressedNoteTimeField = AbstractPolySequencerView.class.getDeclaredField ("lastPressedNoteTime");
        lastPressedNoteTimeField.setAccessible (true);
        lastPressedNoteTimeField.setLong (polySequencerView, 0L);
        polySequencerView.onGridNote (37, 100);
        polySequencerView.onGridNote (37, 0);
        require (polyNoteMemory.containsKey (Integer.valueOf (mappedRoot))
                && polyNoteMemory.containsKey (Integer.valueOf (mappedSecondNote)),
            "Poly programming selection did not persist across a pause between note entries");

        final int polyStepToggleStart = musicalModel.toggleCount ();
        polySequencerView.onGridNote (68, 100); // first step row, column 0 (step 24)
        polySequencerView.onGridNote (68, 0);
        require (musicalModel.toggleCount () == polyStepToggleStart + 2,
            "Poly step pad did not insert every pitch in the persistent note selection");
        final NotePosition polyInsertedRoot = new NotePosition (0, 24, mappedRoot);
        final NotePosition polyInsertedSecond = new NotePosition (0, 24, mappedSecondNote);
        require (musicalModel.noteClip ().getStep (polyInsertedRoot).getState () == StepState.START
                && musicalModel.noteClip ().getStep (polyInsertedSecond).getState () == StepState.START,
            "Poly step did not contain both selected pitches");

        // A normal tap on an occupied Poly step must add only missing selected
        // pitches; it must not clear the notes already in that chord.
        final int mappedThirdNote = polySequencerView.getKeyManager ().map (38);
        final int mappedFourthNote = polySequencerView.getKeyManager ().map (39);
        final NotePosition polyInsertedThird = new NotePosition (0, 24, mappedThirdNote);
        final NotePosition polyInsertedFourth = new NotePosition (0, 24, mappedFourthNote);
        musicalModel.noteClip ().setStep (polyInsertedThird, 80, 0.25);
        polySequencerView.onGridNote (39, 100);
        polySequencerView.onGridNote (39, 0);
        final int occupiedStepToggleStart = musicalModel.toggleCount ();
        polySequencerView.onGridNote (68, 100);
        polySequencerView.onGridNote (68, 0);
        require (musicalModel.toggleCount () == occupiedStepToggleStart + 1,
            "Poly occupied-step insertion did not add only the missing selected pitch");
        require (musicalModel.noteClip ().getStep (polyInsertedRoot).getState () == StepState.START
                && musicalModel.noteClip ().getStep (polyInsertedSecond).getState () == StepState.START
                && musicalModel.noteClip ().getStep (polyInsertedThird).getState () == StepState.START
                && musicalModel.noteClip ().getStep (polyInsertedFourth).getState () == StepState.START,
            "Poly occupied-step insertion removed or replaced existing chord notes");

        // Once all currently selected pitches are present, tapping that same
        // physical step pad must delete the complete step/chord.
        polySequencerView.onGridNote (68, 100);
        polySequencerView.onGridNote (68, 0);
        require (musicalModel.noteClip ().getStep (polyInsertedRoot).getState () == StepState.OFF
                && musicalModel.noteClip ().getStep (polyInsertedSecond).getState () == StepState.OFF
                && musicalModel.noteClip ().getStep (polyInsertedThird).getState () == StepState.OFF
                && musicalModel.noteClip ().getStep (polyInsertedFourth).getState () == StepState.OFF,
            "Poly step pad did not delete an already-programmed chord");

        // Restore the chord for the following independent long-press editor
        // regression; the assertions above specifically validate deletion.
        musicalModel.noteClip ().setStep (polyInsertedRoot, 100, 0.25);
        musicalModel.noteClip ().setStep (polyInsertedSecond, 100, 0.25);
        musicalModel.noteClip ().setStep (polyInsertedThird, 80, 0.25);
        musicalModel.noteClip ().setStep (polyInsertedFourth, 100, 0.25);

        // Long-press opens note editing: normal lower pad removes one note,
        // SELECT+pad selects one remaining pitch, and another step closes edit.
        polySequencerView.onGridNoteLongPress (68);
        final Class<?> sequencerBaseClass = Class.forName ("de.mossgrabers.framework.view.sequencer.AbstractSequencerView");
        final java.lang.reflect.Method getEditNotesMethod = sequencerBaseClass.getDeclaredMethod ("getEditNotes");
        getEditNotesMethod.setAccessible (true);
        @SuppressWarnings ("unchecked")
        final java.util.List<NotePosition> polyEditNotes =
            (java.util.List<NotePosition>) getEditNotesMethod.invoke (polySequencerView);
        require (polyEditNotes.size () == 4 && setup.getSurface ().getKeyTranslationTable ()[36] == -1,
            "Poly long-press did not open note editing and suppress lower-grid note output");
        polySequencerView.onGridNote (36, 100);
        polySequencerView.onGridNote (36, 0);
        require (musicalModel.noteClip ().getStep (polyInsertedRoot).getState () == StepState.OFF
                && musicalModel.noteClip ().getStep (polyInsertedSecond).getState () == StepState.START
                && musicalModel.noteClip ().getStep (polyInsertedThird).getState () == StepState.START
                && musicalModel.noteClip ().getStep (polyInsertedFourth).getState () == StepState.START,
            "Poly lower-pad edit did not remove only the corresponding note from the selected step");

        midi.device ().pressButton (VirtualPush1Device.SELECT);
        polySequencerView.onGridNote (37, 100);
        polySequencerView.onGridNote (37, 0);
        midi.device ().releaseButton (VirtualPush1Device.SELECT);
        @SuppressWarnings ("unchecked")
        final java.util.List<NotePosition> individuallyEditedNotes =
            (java.util.List<NotePosition>) getEditNotesMethod.invoke (polySequencerView);
        require (individuallyEditedNotes.size () == 1 && individuallyEditedNotes.get (0).getNote () == mappedSecondNote,
            "Poly SELECT+lower-pad did not isolate one note for duration editing");

        polySequencerView.onGridNote (69, 100); // next step closes the previous note editor
        polySequencerView.onGridNote (69, 0);
        @SuppressWarnings ("unchecked")
        final java.util.List<NotePosition> editNotesAfterNextStep =
            (java.util.List<NotePosition>) getEditNotesMethod.invoke (polySequencerView);
        require (editNotesAfterNextStep.isEmpty ()
                && setup.getSurface ().getKeyTranslationTable ()[36] == originalRootTranslation,
            "Selecting another Poly step did not close the previous note editor and restore the keyboard mapping");

        // Remove the test notes from both steps so later color/observer checks
        // run against a clean Poly clip.
        for (final NotePosition position: new NotePosition [] {
            polyInsertedSecond, polyInsertedThird, polyInsertedFourth,
            new NotePosition (0, 25, mappedRoot),
            new NotePosition (0, 25, mappedSecondNote),
            new NotePosition (0, 25, mappedFourthNote)
        })
            musicalModel.noteClip ().clearStep (position);
        polyNoteMemory.clear ();
        polySequencerView.getKeyManager ().clearPressedKeys ();

        // Invalid MIDI notes must never be converted into negative Poly clip steps.
        // Seed the lower keyboard's chord memory so the inherited handler would
        // otherwise attempt to write notes when an out-of-grid note is released.
        polySequencerView.onGridNote (36, 100);
        polySequencerView.onGridNote (36, 0);
        polySequencerView.onGridNote (35, 0);
        polySequencerView.onGridNote (100, 0);
        polySequencerView.onGridNote (127, 0);
        polySequencerView.onGridNote (36, 128);
        final NotePosition invalidPolyStep = new NotePosition (0, -8, 0);
        for (int note = 0; note < 128; note++)
        {
            invalidPolyStep.setNote (note);
            require (musicalModel.noteClip ().getStep (invalidPolyStep).getState () == StepState.OFF,
                "Poly Sequencer accepted an out-of-grid MIDI event and wrote a negative clip step " + note);
        }
        invalidPolyStep.setStep (-29);
        for (int note = 0; note < 128; note++)
        {
            invalidPolyStep.setNote (note);
            require (musicalModel.noteClip ().getStep (invalidPolyStep).getState () == StepState.OFF,
                "Poly Sequencer accepted MIDI note 127 and wrote a negative clip step " + note);
        }

        // Exercise the real API-17 ITrackBank observer installed by the pinned
        // DrivenByMoss Poly view. The callback must update only its active view.
        require (!TRACK_NOTE_OBSERVERS.isEmpty (),
            "Virtual track bank did not capture the Poly Sequencer note observer");
        final boolean previousNavigationContext = navigationContext;
        navigationContext = true;
        // ITrackBank.getSelectedItem exposes the page-local track index.
        final int observerTrackIndex = Math.floorMod (trackIndex, 8);
        require (viewManager.getActive () == polySequencerView,
            "Virtual view manager did not expose the active Poly Sequencer instance");
        final Optional<ITrack> selectedObserverTrack = modelReference[0].getCurrentTrackBank ().getSelectedItem ();
        require (selectedObserverTrack.isPresent () && selectedObserverTrack.get ().getIndex () == observerTrackIndex,
            "Virtual current track bank did not expose the note observer's selected track");
        for (final INoteObserver polyNoteObserver: TRACK_NOTE_OBSERVERS)
            polyNoteObserver.call (observerTrackIndex, mappedRoot, 100);
        require (polySequencerView.getKeyManager ().isKeyPressed (36),
            "Active Poly Sequencer did not receive the API-17 track note observer");
        for (final INoteObserver polyNoteObserver: TRACK_NOTE_OBSERVERS)
            polyNoteObserver.call (observerTrackIndex, mappedRoot, 0);
        require (!polySequencerView.getKeyManager ().isKeyPressed (36),
            "Active Poly Sequencer did not receive the API-17 note-off observer");

        viewManager.setActive (Views.SEQUENCER);
        for (final INoteObserver polyNoteObserver: TRACK_NOTE_OBSERVERS)
            polyNoteObserver.call (observerTrackIndex, mappedRoot, 100);
        require (!polySequencerView.getKeyManager ().isKeyPressed (36),
            "Inactive Poly Sequencer accepted an API-17 note observer callback");
        viewManager.setActive (Views.POLY_SEQUENCER);
        require (!polySequencerView.getKeyManager ().isKeyPressed (36),
            "Inactive API-17 note callback left stale pressed-key state after re-entry");
        navigationContext = previousNavigationContext;

        final java.lang.reflect.Method polyGridColor = AbstractPolySequencerView.class.getDeclaredMethod (
            "getGridColor", boolean.class, boolean.class, ITrack.class, int.class);
        polyGridColor.setAccessible (true);
        final String rootColor = (String) polyGridColor.invoke (polySequencerView, true, false, rootTrack, 36);
        final String expectedRootColor = AbstractView.replaceOctaveColorWithTrackColor (rootTrack, Scales.SCALE_COLOR_OCTAVE);
        require (expectedRootColor.equals (rootColor),
            "Poly Sequencer fundamental did not retain the selected track color");

        midi.device ().pressPad (0, 0, 100);
        require (polySequencerView.getKeyManager ().isKeyPressed (mappedRoot),
            "Poly Sequencer lower pad did not trigger its mapped MIDI note");
        final String heldRootColor = (String) polyGridColor.invoke (polySequencerView, true, false, rootTrack, 36);
        require (AbstractPlayView.COLOR_PLAY.equals (heldRootColor),
            "Poly Sequencer held fundamental did not use the same green PLAY feedback as other selected notes; got " + heldRootColor);
        final String recordingRootColor = (String) polyGridColor.invoke (polySequencerView, true, true, rootTrack, 36);
        require (AbstractPlayView.COLOR_RECORD.equals (recordingRootColor),
            "Poly Sequencer held fundamental did not use RECORD feedback while recording; got " + recordingRootColor);
        midi.device ().releasePad (0, 0);
        require (!polySequencerView.getKeyManager ().isKeyPressed (mappedRoot),
            "Poly Sequencer lower pad did not release its mapped MIDI note");

        // Isolate step 0 from notes created by earlier sequencer scenarios.
        final NotePosition clearPolyStep = new NotePosition (0, 0, 0);
        for (int note = 0; note < 128; note++)
        {
            clearPolyStep.setNote (note);
            if (musicalModel.noteClip ().getStep (clearPolyStep).getState () != StepState.OFF)
                musicalModel.noteClip ().clearStep (clearPolyStep);
        }

        // Select a four-note chord on the lower keyboard, then program step 0.
        for (int column = 0; column < 4; column++)
        {
            midi.device ().pressPad (0, column, 100);
            midi.device ().releasePad (0, column);
        }
        midi.device ().pressPad (7, 0, 100);
        midi.device ().releasePad (7, 0);
        for (int note = 36; note <= 39; note++)
            require (musicalModel.noteClip ().getStep (new NotePosition (0, 0, note)).getState () == StepState.START,
                "DrivenByMoss Poly Sequencer did not program selected MIDI note " + note + " in the first step");

        // PUSHdriver's documented Poly gesture is additive: a second tap
        // preserves every note already in the occupied step.
        final int occupiedPolyStepToggleCount = musicalModel.toggleCount ();
        midi.device ().pressPad (7, 0, 100);
        midi.device ().releasePad (7, 0);
        for (int note = 36; note <= 39; note++)
            require (musicalModel.noteClip ().getStep (new NotePosition (0, 0, note)).getState () == StepState.START,
                "Poly Sequencer removed an existing chord note during additive step insertion");
        require (musicalModel.toggleCount () == occupiedPolyStepToggleCount,
            "Poly Sequencer toggled an already-present chord note instead of preserving it");
        for (int note = 36; note <= 39; note++)
            musicalModel.noteClip ().clearStep (new NotePosition (0, 0, note));

        // Restore one long note and verify selected continuation feedback.
        final NotePosition polyLongPosition = new NotePosition (0, 0, 37);
        musicalModel.noteClip ().toggleStep (polyLongPosition, 100);
        musicalModel.noteClip ().updateStepDuration (polyLongPosition, 4 * Resolution.getValueAt (polySequencerView.getResolutionIndex ()));
        final IStepInfo polyContinuation = musicalModel.noteClip ().getStep (new NotePosition (0, 1, 37));
        require (polyContinuation.getState () == StepState.CONTINUE,
            "Virtual clip model did not expose the Poly Sequencer long-note continuation");
        final java.lang.reflect.Method polyStepColor = AbstractPolySequencerView.class.getDeclaredMethod (
            "getStepColor", IStepInfo.class, boolean.class, int.class, List.class);
        polyStepColor.setAccessible (true);
        final String polySelectedColor = (String) polyStepColor.invoke (
            polySequencerView, polyContinuation, true, 1, List.of (polyLongPosition));
        require ("COLOR_STEP_SELECTED".equals (polySelectedColor),
            "Poly Sequencer playhead hid the selected long-note continuation color");

        final java.lang.reflect.Method aggregatePolyStep = AbstractPolySequencerView.class.getDeclaredMethod (
            "getStep", INoteClip.class, int.class);
        aggregatePolyStep.setAccessible (true);
        final int [] aggregateReads = { 0 };
        final INoteClip measuredClip = (INoteClip) java.lang.reflect.Proxy.newProxyInstance (
            INoteClip.class.getClassLoader (), new Class<?> [] { INoteClip.class }, (proxy, method, arguments) -> {
                if ("getStep".equals (method.getName ()))
                    aggregateReads[0]++;
                try
                {
                    return method.invoke (musicalModel.noteClip (), arguments);
                }
                catch (final java.lang.reflect.InvocationTargetException failure)
                {
                    throw failure.getCause ();
                }
            });
        final IStepInfo occupiedAggregate = (IStepInfo) aggregatePolyStep.invoke (
            polySequencerView, measuredClip, 0);
        require (occupiedAggregate.getState () == StepState.START,
            "Poly Sequencer aggregate did not report an occupied multi-note step");
        require (aggregateReads[0] == 38,
            "Poly Sequencer did not stop after the first unmuted START pitch: expected 38 reads, got "
                + aggregateReads[0]);
        final IStepInfo emptyAggregate = (IStepInfo) aggregatePolyStep.invoke (
            polySequencerView, musicalModel.noteClip (), 63);
        require (emptyAggregate.getState () == StepState.OFF && emptyAggregate.isMuted (),
            "Poly Sequencer reused aggregate state leaked from an occupied step into an empty step");

        // The API-17 note observer is routed only while Poly Sequencer is
        // active. A note-off delivered after leaving this view must not leave
        // stale pressed-key or chord-memory state behind on re-entry.
        midi.device ().pressPad (0, 0, 100);
        require (polySequencerView.getKeyManager ().isKeyPressed (mappedRoot),
            "Poly Sequencer did not register the held note before deactivation");
        final NotePosition clearReentryStep = new NotePosition (0, 8, 0);
        for (int note = 0; note < 128; note++)
        {
            clearReentryStep.setNote (note);
            if (musicalModel.noteClip ().getStep (clearReentryStep).getState () != StepState.OFF)
                musicalModel.noteClip ().clearStep (clearReentryStep);
        }
        viewManager.setActive (Views.SEQUENCER);
        midi.device ().releasePad (0, 0);
        viewManager.setActive (Views.POLY_SEQUENCER);
        require (!polySequencerView.getKeyManager ().isKeyPressed (mappedRoot),
            "Poly Sequencer retained a pressed key after note-off arrived while inactive");
        midi.device ().pressPad (6, 0, 100);
        midi.device ().releasePad (6, 0);
        for (int note = 0; note < 128; note++)
            require (musicalModel.noteClip ().getStep (new NotePosition (0, 8, note)).getState () == StepState.OFF,
                "Poly Sequencer reused stale chord memory after view re-entry for note " + note);

        // Changing the active Scale changes the keyboard mapping, not notes
        // already committed to the clip (including pitches outside the Scale).
        scaleModel[0].setChromatic (false);
        scaleModel[0].setScale (Scale.MAJOR);
        scaleModel[0].setScaleOffsetByName ("D");
        polySequencerView.updateNoteMapping ();
        drainScheduled (state, 6);
        require (polySequencerView.getKeyManager ().map (36) == 38
                && polySequencerView.getKeyManager ().map (37) == 40,
            "Poly Sequencer's 32-note keyboard did not follow the newly selected D-major Scale");
        require (musicalModel.noteClip ().getStep (new NotePosition (0, 0, 37)).getState () == StepState.START,
            "Changing Poly Sequencer Scale deleted a previously programmed out-of-scale note");
        viewManager.setActive (Views.SEQUENCER);

        // Assert the actual production sequencer's row-to-MIDI mapping against
        // independent musical expectations, including root, scale and octave.
        require (scaleModel[0] != null, "Production Scales model was not wired into the runtime");
        scaleModel[0].setChromatic (false);
        scaleModel[0].setScale (Scale.MAJOR);
        scaleModel[0].setScaleOffsetByName ("D");
        sequencerView.updateNoteMapping ();
        drainScheduled (state, 6);
        assertSequencerNotes (sequencerView, musicalModel,
            new int [] { 38, 40, 42, 43, 45, 47, 49 }, "D major");

        scaleModel[0].setScale (Scale.MINOR_PENTATONIC);
        scaleModel[0].setScaleOffsetByName ("G");
        sequencerView.updateNoteMapping ();
        drainScheduled (state, 6);
        assertSequencerNotes (sequencerView, musicalModel,
            new int [] { 43, 46, 48, 50, 53, 55, 58 }, "G minor pentatonic");

        scaleModel[0].setScale (Scale.MAJOR);
        scaleModel[0].setScaleOffsetByName ("C");
        final java.lang.reflect.Method updateOctave = sequencerView.getClass ().getSuperclass ()
            .getDeclaredMethod ("updateOctave", int.class);
        updateOctave.setAccessible (true);
        updateOctave.invoke (sequencerView, 48);
        drainScheduled (state, 6);
        assertSequencerNotes (sequencerView, musicalModel,
            new int [] { 48, 50, 52, 53, 55, 57, 59 }, "C major octave-up");

        updateOctave.invoke (sequencerView, 36);
        scaleModel[0].setChromatic (true);
        sequencerView.updateNoteMapping ();
        drainScheduled (state, 6);
        assertSequencerNotes (sequencerView, musicalModel,
            new int [] { 36, 37, 38, 39, 40, 41, 42 }, "chromatic");

        // Out-of-range MIDI notes must not become negative step coordinates
        // or false loop-page gestures in the inherited Push note sequencer.
        musicalModel.setEditPage (2);
        sequencerView.onGridNote (35, 0);
        sequencerView.onGridNote (100, 127);
        sequencerView.onGridNote (100, 0);
        sequencerView.onGridNote (127, 127);
        sequencerView.onGridNote (127, 0);
        sequencerView.onGridNote (36, 128);
        require (musicalModel.editPage () == 2,
            "Classic Sequencer treated out-of-range MIDI notes as loop-page pads");
        musicalModel.setEditPage (0);

        // A moving playhead must alter the production pad-grid feedback, not
        // merely update an internal clip cursor.
        scaleModel[0].setChromatic (false);
        musicalModel.setEditPage (0);
        sequencerView.updateNoteMapping ();
        drainScheduled (state, 6);
        // The production sequencer highlights an occupied step; create the
        // same note on adjacent steps so the playhead has visible feedback to follow.
        musicalModel.noteClip ().setStep (new NotePosition (0, 5, 36), 100, 0.25);
        musicalModel.noteClip ().setStep (new NotePosition (0, 6, 36), 100, 0.25);
        musicalModel.setCurrentStep (5);
        sequencerView.drawGrid ();
        setup.flush ();
        drainScheduled (state, 6);
        hardware.flush ();
        final int [] padColorsAtStepFive = new int [64];
        for (int i = 0; i < padColorsAtStepFive.length; i++)
            padColorsAtStepFive[i] = surface.getPadGrid ().getLightInfo (36 + i).getColor ();
        musicalModel.setCurrentStep (6);
        sequencerView.drawGrid ();
        setup.flush ();
        drainScheduled (state, 6);
        hardware.flush ();
        int changedPlayheadLeds = 0;
        for (int i = 0; i < padColorsAtStepFive.length; i++)
            if (padColorsAtStepFive[i] != surface.getPadGrid ().getLightInfo (36 + i).getColor ())
                changedPlayheadLeds++;
        require (changedPlayheadLeds > 0,
            "Sequencer playhead movement did not update the production pad-grid LED state");

        // Regression: Bitwig reports the clip's full 128-step length, while
        // the Push 1 grid displays eight columns per page. The playhead must
        // remain visible after auto-follow moves beyond page zero.
        state.playing = true;
        musicalModel.setEditPage (0);
        // Earlier boundary checks deliberately disabled auto-follow through
        // manual arrows. Selecting the current page restores the live-follow mode.
        musicalModel.setCurrentStep (5);
        sequencerView.onGridNote (92, 100);
        sequencerView.onGridNote (92, 0);
        musicalModel.noteClip ().setStep (new NotePosition (0, 0, 36), 100, 0.25);
        musicalModel.noteClip ().setStep (new NotePosition (0, 1, 36), 100, 0.25);
        musicalModel.setCurrentStep (8);
        sequencerView.drawGrid ();
        setup.flush ();
        drainScheduled (state, 6);
        hardware.flush ();
        require (musicalModel.editPage () == 1,
            "Sequencer playhead did not auto-follow from page zero to page one");
        final int [] pageOneAtStepEight = new int [64];
        for (int i = 0; i < pageOneAtStepEight.length; i++)
            pageOneAtStepEight[i] = surface.getPadGrid ().getLightInfo (36 + i).getColor ();
        musicalModel.setCurrentStep (9);
        sequencerView.drawGrid ();
        setup.flush ();
        drainScheduled (state, 6);
        hardware.flush ();
        int pageOnePlayheadChanges = 0;
        for (int i = 0; i < pageOneAtStepEight.length; i++)
            if (pageOneAtStepEight[i] != surface.getPadGrid ().getLightInfo (36 + i).getColor ())
                pageOnePlayheadChanges++;
        require (pageOnePlayheadChanges > 0,
            "Sequencer playhead LED stopped following steps on page one");

        // Manual arrow paging locks the selected page; selecting the live
        // playhead page on the top row restores automatic following.
        musicalModel.setCurrentStep (16);
        sequencerView.drawGrid ();
        setup.flush ();
        drainScheduled (state, 6);
        require (musicalModel.editPage () == 2,
            "Sequencer playhead did not auto-follow to page two");
        sequencerView.onRight (ButtonEvent.DOWN);
        require (musicalModel.editPage () == 3,
            "Manual sequencer paging did not select page three");
        sequencerView.drawGrid ();
        setup.flush ();
        drainScheduled (state, 6);
        require (musicalModel.editPage () == 3,
            "Sequencer auto-follow overrode a manually selected page");

        // A single page tap away from the playhead locks that page; tapping
        // the live page again restores follow without requiring the arrows.
        // Exercise the real MIDI input path from a physical top-row Push pad,
        // not a direct call to the view callback. Pad row 7 is the page row;
        // columns 0..7 must select clip pages 0..7.
        int pagePadWritesBefore = musicalModel.setStepCalls;
        for (int page = 0; page < 8; page++)
        {
            midi.device ().pressPad (7, page, 100);
            midi.device ().releasePad (7, page);
            require (musicalModel.editPage () == page,
                "Physical Push top-row pad " + page + " did not select MIDI clip page " + page
                    + "; actual page=" + musicalModel.editPage ());
        }
        require (musicalModel.setStepCalls == pagePadWritesBefore,
            "A physical clip-page selector pad inserted or edited a MIDI note");

        // A single page tap away from the playhead locks that page; tapping
        // the live page again restores follow, through the actual MIDI input path.
        midi.device ().pressPad (7, 4, 100); // page 4
        midi.device ().releasePad (7, 4);
        require (musicalModel.editPage () == 4,
            "Single physical page-pad tap did not select the requested edit page");
        sequencerView.drawGrid ();
        setup.flush ();
        drainScheduled (state, 6);
        require (musicalModel.editPage () == 4,
            "Single page-pad selection did not lock the display against playhead follow");

        midi.device ().pressPad (7, 2, 100);
        midi.device ().releasePad (7, 2);
        require (musicalModel.editPage () == 2,
            "Selecting the current playhead page by physical pad did not restore the live page");
        // A two-page loop gesture must wait for both releases. Releasing
        // the first pad first must not degrade the gesture into page selection.
        final double pageLength = 8 * musicalModel.stepLength ();
        musicalModel.noteClip ().setLoopStart (0.0);
        musicalModel.noteClip ().setLoopLength (16.0);
        midi.device ().pressPad (7, 2, 100); // page 2
        midi.device ().pressPad (7, 4, 100); // page 4
        midi.device ().releasePad (7, 2);   // release first pad first
        require (musicalModel.editPage () == 2
                && musicalModel.noteClip ().getLoopStart () == 0.0
                && musicalModel.noteClip ().getLoopLength () == 16.0,
            "Sequencer committed a two-page loop before both pads were released");
        midi.device ().releasePad (7, 4);
        require (musicalModel.noteClip ().getLoopStart () == 2 * pageLength
                && musicalModel.noteClip ().getLoopLength () == 3 * pageLength,
            "Sequencer two-pad gesture did not set the expected page range");
        require (musicalModel.editPage () == 2,
            "Two-pad loop gesture unexpectedly changed the selected edit page");

        // Repeat the same production-view gesture with the opposite release
        // order. DrivenByMoss' default handler commits on the first release;
        // PUSHdriver must keep owning the gesture until the final release.
        musicalModel.noteClip ().setLoopStart (0.0);
        musicalModel.noteClip ().setLoopLength (16.0);
        midi.device ().pressPad (7, 2, 100); // page 2
        midi.device ().pressPad (7, 4, 100); // page 4
        midi.device ().releasePad (7, 4);   // release second pad first
        require (musicalModel.editPage () == 2
                && musicalModel.noteClip ().getLoopStart () == 0.0
                && musicalModel.noteClip ().getLoopLength () == 16.0,
            "Reverse-order gesture committed before the final page-pad release");
        midi.device ().releasePad (7, 2);
        require (musicalModel.noteClip ().getLoopStart () == 2 * pageLength
                && musicalModel.noteClip ().getLoopLength () == 3 * pageLength,
            "Reverse-order two-pad gesture did not produce the same loop range");
        require (musicalModel.editPage () == 2,
            "Reverse-order loop gesture changed the selected edit page");

        // Verify all eight grid resolutions against Bitwig's beat-based loop
        // contract. Triplet page lengths are fractional; 1/32T must not collapse
        // to a zero-length page, and the physical page LEDs must show the loop.
        final int savedResolution = sequencerView.getResolutionIndex ();
        for (int resolution = 0; resolution < Resolution.values ().length; resolution++)
        {
            sequencerView.setResolutionIndex (resolution);
            final double pageBeats = 8.0 * Resolution.getValueAt (resolution);
            musicalModel.noteClip ().setLoopStart (0.0);
            musicalModel.noteClip ().setLoopLength (pageBeats);
            midi.device ().pressPad (7, 1, 100);
            midi.device ().pressPad (7, 3, 100);
            midi.device ().releasePad (7, 1);
            require (musicalModel.noteClip ().getLoopStart () == 0.0
                    && musicalModel.noteClip ().getLoopLength () == pageBeats,
                "Fractional sequencer loop changed before both page pads were released at resolution " + resolution);
            midi.device ().releasePad (7, 3);
            require (Math.abs (musicalModel.noteClip ().getLoopStart () - pageBeats) < 1.0e-12
                    && Math.abs (musicalModel.noteClip ().getLoopLength () - 3.0 * pageBeats) < 1.0e-12,
                "Classic Sequencer did not apply exact fractional page boundaries at resolution " + resolution
                    + ": start=" + musicalModel.noteClip ().getLoopStart ()
                    + ", length=" + musicalModel.noteClip ().getLoopLength ()
                    + ", expected page=" + pageBeats);
            sequencerView.drawGrid ();
            setup.flush ();
            drainScheduled (state, 6);
            hardware.flush ();
            final int inLoopPageColor = surface.getPadGrid ().getLightInfo (93).getColor ();
            final int outsideLoopPageColor = surface.getPadGrid ().getLightInfo (96).getColor ();
            require (inLoopPageColor != outsideLoopPageColor,
                "Classic Sequencer page LEDs did not distinguish fractional loop and outside pages at resolution " + resolution);
        }
        sequencerView.setResolutionIndex (savedResolution);

        musicalModel.setCurrentStep (24);
        sequencerView.drawGrid ();
        setup.flush ();
        drainScheduled (state, 6);
        require (musicalModel.editPage () == 3,
            "Sequencer did not resume auto-follow after selecting the playhead page");

        // Leaving the Classic Sequencer must reset its page-follow policy.
        // Lock a different page, switch views, then re-enter while the playhead
        // is on page three. The activation hook must restore automatic follow.
        sequencerView.onRight (ButtonEvent.DOWN);
        require (musicalModel.editPage () == 4,
            "Manual paging did not lock the Classic Sequencer before view transition");
        final Class<?> noteSequencerBaseClass = Class.forName ("de.mossgrabers.framework.view.sequencer.AbstractNoteSequencerView");
        final java.lang.reflect.Field classicLoopPadPressed = noteSequencerBaseClass.getDeclaredField ("loopPadPressed");
        classicLoopPadPressed.setAccessible (true);
        final java.lang.reflect.Field classicCopyNote = noteSequencerBaseClass.getDeclaredField ("copyNote");
        classicCopyNote.setAccessible (true);
        classicLoopPadPressed.setInt (sequencerView, 4);
        classicCopyNote.set (sequencerView, new DefaultStepInfo ());
        sequencerView.getKeyManager ().setKeyPressed (0, 100);
        viewManager.setActive (Views.DRUM);
        require (classicLoopPadPressed.getInt (sequencerView) == -1 && classicCopyNote.get (sequencerView) == null
                && !sequencerView.getKeyManager ().isKeyPressed (0),
            "Leaving Classic Sequencer retained an incomplete page/copy gesture or pressed-key feedback");
        viewManager.setActive (Views.SEQUENCER);
        musicalModel.setEditPage (0);
        sequencerView.drawGrid ();
        setup.flush ();
        drainScheduled (state, 6);
        require (musicalModel.editPage () == 3,
            "Re-entering the Classic Sequencer did not reset page-follow state");

        navigationContext = true;
        viewManager.setPreferredView (0, Views.DRUM);
        viewManager.setPreferredView (1, Views.DRUM);
        viewManager.setPreferredView (2, Views.DRUM);
        final int togglesBeforeDrum = musicalModel.toggleCount ();
        viewManager.setActive (Views.DRUM);
        final DrumView drumView = (DrumView) viewManager.get (Views.DRUM);
        drumView.updateNoteMapping ();
        drainScheduled (state, 6);
        drumView.updateControlSurface ();
        require (drumView.isActive () && musicalModel.canHoldNotes (), "Drum view or note-capable track was not active");
        final int drumBeforeInvalidGridNotes = musicalModel.toggleCount ();
        drumView.onGridNote (35, 100);
        drumView.onGridNote (35, 0);
        drumView.onGridNote (100, 100);
        drumView.onGridNote (100, 0);
        drumView.onGridNote (36, 128);
        require (musicalModel.toggleCount () == drumBeforeInvalidGridNotes,
            "Drum hybrid accepted out-of-range Push pad notes and mutated the clip");
        // The MIDI boundary is 36..99. Long-press callbacks outside it must be ignored
        // before ButtonID.get() or clip editing can receive an invalid pad index.
        drumView.onGridNoteLongPress (35);
        drumView.onGridNoteLongPress (100);
        drumView.onGridNote (36, 96);
        drumView.onGridNote (36, 0);
        drumView.onGridNote (68, 96);
        drumView.onGridNote (68, 0);
        require (musicalModel.toggleCount () == togglesBeforeDrum + 1 && musicalModel.lastToggle ().getStep () == 24,
            "Drum view did not map its sequencer row to the expected clip step: toggles="
                + musicalModel.toggleCount () + ", last=" + musicalModel.lastToggle ().getStep ()
                + ", note=" + musicalModel.lastToggle ().getNote ());
        require (musicalModel.lastToggle ().getNote () >= 0 && musicalModel.lastToggle ().getNote () <= 127,
            "Drum view produced an invalid drum note row");

        // The hybrid Drum view's loop selector is a 32-step page, not the
        // classic view's eight-step page. Its loop math and LEDs must preserve
        // fractional triplet durations for every supported resolution.
        final int savedDrumResolution = drumView.getResolutionIndex ();
        for (int resolution = 0; resolution < Resolution.values ().length; resolution++)
        {
            drumView.setResolutionIndex (resolution);
            final double pageBeats = 32.0 * Resolution.getValueAt (resolution);
            musicalModel.noteClip ().setLoopStart (0.0);
            musicalModel.noteClip ().setLoopLength (pageBeats);
            drumView.onGridNote (65, 100); // hybrid Drum page pad 1
            drumView.onGridNote (67, 100); // hybrid Drum page pad 3
            drumView.onGridNote (67, 0);
            drumView.onGridNote (65, 0);
            require (Math.abs (musicalModel.noteClip ().getLoopStart () - pageBeats) < 1.0e-12
                    && Math.abs (musicalModel.noteClip ().getLoopLength () - 3.0 * pageBeats) < 1.0e-12,
                "Hybrid Drum loop did not preserve the exact 32-step page duration at resolution " + resolution
                    + ": start=" + musicalModel.noteClip ().getLoopStart ()
                    + ", length=" + musicalModel.noteClip ().getLoopLength ()
                    + ", expected page=" + pageBeats);
        }
        drumView.setResolutionIndex (savedDrumResolution);

        // Toggling Accent while a loop pad is held repurposes the area
        // for velocity selection. The abandoned page gesture must not survive
        // the transition and combine with the next ordinary page tap.
        final double loopStartBeforeAccentInterruption = musicalModel.noteClip ().getLoopStart ();
        final double loopLengthBeforeAccentInterruption = musicalModel.noteClip ().getLoopLength ();
        musicalModel.setEditPage (0);
        if (setup.getSurface ().getConfiguration ().isAccentActive ())
            midi.device ().tapButton (VirtualPush1Device.ACCENT);
        // Toggle Accent on and back off before releasing the held page pad.
        // The Accent command must cancel the gesture at button-down time.
        drumView.onGridNote (65, 100);
        midi.device ().tapButton (VirtualPush1Device.ACCENT);
        midi.device ().tapButton (VirtualPush1Device.ACCENT);
        drumView.onGridNote (65, 0);
        drumView.onGridNote (67, 100);
        drumView.onGridNote (67, 0);
        require (musicalModel.noteClip ().getLoopStart () == loopStartBeforeAccentInterruption
                && musicalModel.noteClip ().getLoopLength () == loopLengthBeforeAccentInterruption,
            "Accent on/off transition before pad release left a stale Drum loop gesture");

        // Also cover release while Accent remains active, where the loop row
        // is temporarily used as the velocity selector.
        musicalModel.setEditPage (0);
        drumView.onGridNote (65, 100);
        midi.device ().tapButton (VirtualPush1Device.ACCENT);
        drumView.onGridNote (65, 0);
        midi.device ().tapButton (VirtualPush1Device.ACCENT);
        drumView.onGridNote (67, 100);
        drumView.onGridNote (67, 0);
        require (musicalModel.noteClip ().getLoopStart () == loopStartBeforeAccentInterruption
                && musicalModel.noteClip ().getLoopLength () == loopLengthBeforeAccentInterruption,
            "Accent transition while the page pad was held altered the next Drum page tap");

        // A mode switch may interrupt a loop-page press or duplicate gesture.
        // Deactivation must discard both transient states, and permanent API-17
        // observers must not repopulate pressed-key feedback while Drum is inactive.
        final Class<?> drumBaseClass = drumView.getClass ().getSuperclass ();
        final java.lang.reflect.Field loopPadPressedField = drumBaseClass.getDeclaredField ("loopPadPressed");
        loopPadPressedField.setAccessible (true);
        final java.lang.reflect.Field copyNoteField = drumBaseClass.getDeclaredField ("copyNote");
        copyNoteField.setAccessible (true);
        loopPadPressedField.setInt (drumView, 5);
        copyNoteField.set (drumView, new DefaultStepInfo ());
        viewManager.setActive (Views.SEQUENCER);
        require (loopPadPressedField.getInt (drumView) == -1 && copyNoteField.get (drumView) == null,
            "Leaving Drum retained an incomplete loop-pad or duplicate-source gesture");

        final java.lang.reflect.Field selectedDrumPadField = drumBaseClass.getDeclaredField ("selectedPad");
        selectedDrumPadField.setAccessible (true);
        selectedDrumPadField.setInt (drumView, 5);
        drumView.onGridNote (36, 100);
        drumView.onGridNote (36, 0);
        require (selectedDrumPadField.getInt (drumView) == 5 && !drumView.getKeyManager ().isKeyPressed (36),
            "Inactive hybrid Drum accepted pad input or changed its selected sound");

        final Drum4View drum4ObserverView = (Drum4View) viewManager.get (Views.DRUM4);
        final Drum8View drum8ObserverView = (Drum8View) viewManager.get (Views.DRUM8);
        for (final INoteObserver observer: TRACK_NOTE_OBSERVERS)
            observer.call (Math.floorMod (trackIndex, 8), 60, 100);
        require (!drumView.getKeyManager ().isKeyPressed (60)
                && !drum4ObserverView.getKeyManager ().isKeyPressed (60)
                && !drum8ObserverView.getKeyManager ().isKeyPressed (60),
            "Inactive drum sequencer observer repopulated pressed-key state");
        viewManager.setActive (Views.DRUM);
        for (final INoteObserver observer: TRACK_NOTE_OBSERVERS)
            observer.call (Math.floorMod (trackIndex, 8), 60, 100);
        require (drumView.getKeyManager ().isKeyPressed (60)
                && !drum4ObserverView.getKeyManager ().isKeyPressed (60)
                && !drum8ObserverView.getKeyManager ().isKeyPressed (60),
            "Drum note observer feedback was not isolated to the active sequencer view");
        for (final INoteObserver observer: TRACK_NOTE_OBSERVERS)
            observer.call (Math.floorMod (trackIndex, 8), 60, 0);
        require (!drumView.getKeyManager ().isKeyPressed (60),
            "Active Drum note-off observer did not clear pressed-key feedback");

        // Drum 4 and Drum 8 have distinct lane/step geometries. Exercise their
        // actual production views with press/release pairs and assert the
        // resulting API-17 note-clip coordinates, not only registration/rendering.
        final Drum4View drum4View = (Drum4View) viewManager.get (Views.DRUM4);
        viewManager.setPreferredView (mixerModel.selectedTrack, Views.DRUM4);
        viewManager.setActive (Views.DRUM4);
        drum4View.updateNoteMapping ();
        drainScheduled (state, 6);
        drum4View.updateControlSurface ();
        require (drum4View.isActive (), "Drum 4 view did not become active");
        final int drum4BeforeInvalidGridNotes = musicalModel.toggleCount ();
        drum4View.onGridNote (35, 100);
        drum4View.onGridNote (35, 0);
        drum4View.onGridNote (100, 100);
        drum4View.onGridNote (100, 0);
        drum4View.onGridNote (36, 128);
        require (musicalModel.toggleCount () == drum4BeforeInvalidGridNotes,
            "Drum 4 accepted out-of-range Push pad notes and mutated the clip");
        drum4View.onGridNoteLongPress (35);
        drum4View.onGridNoteLongPress (100);
        final int drum4ToggleStart = musicalModel.toggleCount ();
        final int [] drum4PadIndices = { 0, 7, 32, 39, 8, 40 };
        final int [] drum4ExpectedSteps = { 8, 15, 0, 7, 8, 0 };
        final int [] drum4ExpectedNoteOffsets = { 0, 0, 0, 0, 1, 1 };
        int drum4BaseNote = -1;
        for (int i = 0; i < drum4PadIndices.length; i++)
        {
            final int padNote = 36 + drum4PadIndices[i];
            drum4View.onGridNote (padNote, 96);
            drum4View.onGridNote (padNote, 0);
            final NotePosition written = musicalModel.lastToggle ();
            if (i == 0)
                drum4BaseNote = written.getNote ();
            require (written.getStep () == drum4ExpectedSteps[i]
                    && written.getNote () == drum4BaseNote + drum4ExpectedNoteOffsets[i],
                "Drum 4 pad " + padNote + " mapped to step/note " + written.getStep () + "/" + written.getNote ()
                    + " instead of " + drum4ExpectedSteps[i] + "/" + (drum4BaseNote + drum4ExpectedNoteOffsets[i]));
        }
        require (musicalModel.toggleCount () == drum4ToggleStart + drum4PadIndices.length,
            "Drum 4 did not write exactly one clip step for each released sequencer pad");

        final Drum8View drum8View = (Drum8View) viewManager.get (Views.DRUM8);
        viewManager.setPreferredView (mixerModel.selectedTrack, Views.DRUM8);
        viewManager.setActive (Views.DRUM8);
        drum8View.updateNoteMapping ();
        drainScheduled (state, 6);
        drum8View.updateControlSurface ();
        require (drum8View.isActive (), "Drum 8 view did not become active");
        final int drum8BeforeInvalidGridNotes = musicalModel.toggleCount ();
        drum8View.onGridNote (35, 100);
        drum8View.onGridNote (35, 0);
        drum8View.onGridNote (100, 100);
        drum8View.onGridNote (100, 0);
        drum8View.onGridNote (36, 128);
        require (musicalModel.toggleCount () == drum8BeforeInvalidGridNotes,
            "Drum 8 accepted out-of-range Push pad notes and mutated the clip");
        drum8View.onGridNoteLongPress (35);
        drum8View.onGridNoteLongPress (100);
        final int drum8ToggleStart = musicalModel.toggleCount ();
        final int [] drum8PadIndices = { 0, 7, 8, 56, 63 };
        final int [] drum8ExpectedSteps = { 0, 7, 0, 0, 7 };
        final int [] drum8ExpectedNoteOffsets = { 0, 0, 1, 7, 7 };
        int drum8BaseNote = -1;
        for (int i = 0; i < drum8PadIndices.length; i++)
        {
            final int padNote = 36 + drum8PadIndices[i];
            drum8View.onGridNote (padNote, 96);
            drum8View.onGridNote (padNote, 0);
            final NotePosition written = musicalModel.lastToggle ();
            if (i == 0)
                drum8BaseNote = written.getNote ();
            require (written.getStep () == drum8ExpectedSteps[i]
                    && written.getNote () == drum8BaseNote + drum8ExpectedNoteOffsets[i],
                "Drum 8 pad " + padNote + " mapped to step/note " + written.getStep () + "/" + written.getNote ()
                    + " instead of " + drum8ExpectedSteps[i] + "/" + (drum8BaseNote + drum8ExpectedNoteOffsets[i]));
        }
        require (musicalModel.toggleCount () == drum8ToggleStart + drum8PadIndices.length,
            "Drum 8 did not write exactly one clip step for each released sequencer pad");

        // Push 1 In/Out are clip-page controls in every drum sequencer view.
        // Exercise the real MIDI bindings in Drum, Drum 4 and Drum 8, including
        // the DOWN+UP tap contract: one tap must move exactly one page, with
        // In moving forward and Out returning to the previous page.
        final Views [] drumSequencerViews = { Views.DRUM, Views.DRUM4, Views.DRUM8 };
        for (final Views drumViewID: drumSequencerViews)
        {
            viewManager.setActive (drumViewID);
            musicalModel.setEditPage (3);
            final int forwardBefore = musicalModel.pageForwardCount ();
            final int backwardBefore = musicalModel.pageBackCount ();
            requireButtonMidiDelivery (midi, VirtualPush1Device.IN, drumViewID + " page In");
            require (musicalModel.editPage () == 4 && musicalModel.pageForwardCount () == forwardBefore + 1,
                drumViewID + " In must advance exactly one clip page");
            requireButtonMidiDelivery (midi, VirtualPush1Device.OUT, drumViewID + " page Out");
            require (musicalModel.editPage () == 3 && musicalModel.pageBackCount () == backwardBefore + 1,
                drumViewID + " Out must return exactly one clip page");
        }

        // Drum 64 is a pad-playing view, not a clip-step sequencer. Its In/Out
        // buttons must not accidentally page the note clip; pad-bank octave
        // navigation remains owned by the existing Drum64 view controls.
        viewManager.setActive (Views.DRUM64);
        musicalModel.setEditPage (3);
        final int drum64ForwardBefore = musicalModel.pageForwardCount ();
        final int drum64BackwardBefore = musicalModel.pageBackCount ();
        requireButtonMidiDelivery (midi, VirtualPush1Device.IN, "Drum64 page In");
        requireButtonMidiDelivery (midi, VirtualPush1Device.OUT, "Drum64 page Out");
        require (musicalModel.editPage () == 3
                && musicalModel.pageForwardCount () == drum64ForwardBefore
                && musicalModel.pageBackCount () == drum64BackwardBefore,
            "Drum64 In/Out must not change clip-step pages");

        viewManager.setPreferredView (mixerModel.selectedTrack, Views.DRUM);

        navigationContext = true;
        viewManager.setActive (Views.DRUM64);
        final Drum64View drum64View = (Drum64View) viewManager.get (Views.DRUM64);
        drum64View.updateNoteMapping ();
        drainScheduled (state, 6);
        drum64View.updateControlSurface ();
        final java.lang.reflect.Field selectedPadField = drum64View.getClass ().getSuperclass ().getDeclaredField ("selectedPad");
        selectedPadField.setAccessible (true);
        for (int note = 36; note < 100; note++)
        {
            final int index = note - 36;
            final int x = index % 8;
            final int y = index / 8;
            final int expectedPad = x / 4 * 32 + y / 4 * 16 + y % 4 * 4 + x % 4;
            drum64View.onGridNote (note, 100);
            drum64View.onGridNote (note, 0);
            require (selectedPadField.getInt (drum64View) == expectedPad,
                "Drum64 pad note " + note + " mapped to " + selectedPadField.getInt (drum64View)
                    + " instead of " + expectedPad);
        }
        final int selectedPadBeforeInvalidInput = selectedPadField.getInt (drum64View);
        drum64View.onGridNote (35, 100);
        drum64View.onGridNote (35, 0);
        drum64View.onGridNote (100, 100);
        drum64View.onGridNote (100, 0);
        drum64View.onGridNote (127, 100);
        drum64View.onGridNote (127, 0);
        drum64View.onGridNote (36, 128);
        require (selectedPadField.getInt (drum64View) == selectedPadBeforeInvalidInput,
            "Drum64 changed its selected pad in response to MIDI notes outside the physical Push grid");
        // API-17 track-note observers are another external boundary: malformed
        // note numbers must not index the fixed 128-entry Drum64 pressed-key array.
        final java.lang.reflect.Method drum64NoteObserver = drum64View.getClass ().getSuperclass ()
            .getDeclaredMethod ("updateNote", int.class, int.class, int.class);
        drum64NoteObserver.setAccessible (true);
        final java.lang.reflect.Field drum64PressedKeysField = drum64View.getClass ().getSuperclass ()
            .getDeclaredField ("pressedKeys");
        drum64PressedKeysField.setAccessible (true);
        final int [] drum64PressedKeys = (int []) drum64PressedKeysField.get (drum64View);
        final boolean previousDrum64NavigationContext = navigationContext;
        navigationContext = true;
        final int drum64ObserverTrack = Math.floorMod (trackIndex, 8);
        drum64NoteObserver.invoke (drum64View, drum64ObserverTrack, 60, 100);
        require (drum64PressedKeys[60] == 100, "Drum64 did not reflect a valid host note-on callback");
        drum64NoteObserver.invoke (drum64View, drum64ObserverTrack, 60, 0);
        require (drum64PressedKeys[60] == 0, "Drum64 did not reflect a valid host note-off callback");
        final int [] pressedKeysBeforeInvalidObserver = drum64PressedKeys.clone ();
        drum64NoteObserver.invoke (drum64View, drum64ObserverTrack, -1, 100);
        drum64NoteObserver.invoke (drum64View, drum64ObserverTrack, 128, 100);
        navigationContext = previousDrum64NavigationContext;
        require (java.util.Arrays.equals (drum64PressedKeys, pressedKeysBeforeInvalidObserver),
            "Drum64 host note observer accepted MIDI notes outside 0..127");

        // Invalid MIDI pad addresses must not alter Drum64 selection or index its state arrays.
        final int selectedPadBeforeInvalidDrum64 = selectedPadField.getInt (drum64View);
        drum64View.onGridNote (35, 100);
        drum64View.onGridNote (35, 0);
        drum64View.onGridNote (100, 100);
        drum64View.onGridNote (100, 0);
        require (selectedPadField.getInt (drum64View) == selectedPadBeforeInvalidDrum64,
            "Drum64 accepted an out-of-range Push MIDI note and changed its selected pad");

        viewManager.setPreferredView (0, Views.DRUM);
        viewManager.setPreferredView (1, Views.DRUM);
        viewManager.setPreferredView (2, Views.DRUM);
        viewManager.setActive (Views.DRUM);
        mixerModel.selectTrack (0);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);

        // Exercise real track-selection callbacks, not just the drum note mapper.
        // Classic Drum must retain a valid 4x4 pad index for each track.
        final java.lang.reflect.Field drumSelectedPadField = drumView.getClass ().getSuperclass ().getDeclaredField ("selectedPad");
        drumSelectedPadField.setAccessible (true);
        drumView.setSelectedPad (7);
        mixerModel.selectTrack (1);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        drumView.setSelectedPad (11);
        mixerModel.selectTrack (2);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        drumView.setSelectedPad (15);
        mixerModel.selectTrack (1);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (drumSelectedPadField.getInt (drumView) == 11,
            "Drum did not restore track A's selected pad after switching A -> B -> A");
        mixerModel.selectTrack (2);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (drumSelectedPadField.getInt (drumView) == 15,
            "Drum did not restore track B's selected pad after switching back from A");

        // Classic Drum must restore the note offset per track as well as the
        // selected pad. Reconcile again after a simulated late Bitwig bank
        // rebind, which otherwise resets the visible pad range to its default.
        scaleModel[0].incDrumOffset (24);
        require (scaleModel[0].getDrumOffset () == 60, "Drum track B offset setup failed");
        mixerModel.selectTrack (1);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (scaleModel[0].getDrumOffset () == 36,
            "Drum first-visit track did not start at its default note offset");
        scaleModel[0].incDrumOffset (16);
        mixerModel.selectTrack (2);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (scaleModel[0].getDrumOffset () == 60,
            "Drum did not restore track B's note offset after switching tracks");
        mixerModel.selectTrack (1);
        drainScheduled (state, 1);
        require (scaleModel[0].getDrumOffset () == 52,
            "Drum did not restore track A's independently edited note offset");
        require (drumSelectedPadField.getInt (drumView) == 11,
            "Drum did not restore track A's last selected pad together with its saved offset");
        // Simulate Bitwig publishing the selected track before its drum bank
        // has completed a later rebind. Remaining scheduled reconciliations
        // must put the bank back at the restored offset.
        musicalModel.scrollPosition[0] = 36;
        for (final long delay: new long [] { 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (musicalModel.scrollPosition[0] == 52,
            "Classic Drum did not reconcile a late host bank rebind to the track's saved offset");
        mixerModel.selectTrack (2);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (scaleModel[0].getDrumOffset () == 60,
            "Drum did not retain track B's offset after the late-bank-rebind regression");

        // A third independently visited track must retain its own offset too;
        // this prevents a two-track implementation from passing by accident.
        viewManager.setPreferredView (3, Views.DRUM);
        mixerModel.selectTrack (3);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (scaleModel[0].getDrumOffset () == 36,
            "Drum third track did not start at its independent default offset");
        scaleModel[0].incDrumOffset (8);
        require (scaleModel[0].getDrumOffset () == 44,
            "Drum third-track offset setup failed");
        mixerModel.selectTrack (1);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (scaleModel[0].getDrumOffset () == 52,
            "Visiting the third Drum track changed the first track's saved offset");
        mixerModel.selectTrack (2);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (scaleModel[0].getDrumOffset () == 60,
            "Visiting the third Drum track changed the second track's saved offset");
        mixerModel.selectTrack (3);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);
        require (scaleModel[0].getDrumOffset () == 44 && musicalModel.scrollPosition[0] == 44,
            "Drum did not restore the third track's independent offset and Bitwig bank position");

        // On Push 1 the lower physical row selects Ribbon functions; the
        // upper row remains assigned to CC and Note Repeat choices.
        final var drumRibbonConfig = surface.getConfiguration ();
        final var ribbonMenu = new de.mossgrabers.controller.ableton.push.mode.RibbonMode (surface, modelReference[0]);
        ribbonMenu.onSecondRow (6, ButtonEvent.UP);
        require (drumRibbonConfig.getRibbonMode () == de.mossgrabers.controller.ableton.push.PushConfiguration.RIBBON_MODE_DRUM,
            "Push 1 lower-row function item 7 did not select the Drum function");
        ribbonMenu.onFirstRow (6, ButtonEvent.UP);
        require (drumRibbonConfig.getRibbonMode () == de.mossgrabers.controller.ableton.push.PushConfiguration.RIBBON_MODE_DRUM
                && drumRibbonConfig.getRibbonNoteRepeat () == de.mossgrabers.controller.ableton.push.PushConfiguration.NOTE_REPEAT_PERIOD,
            "Push 1 upper-row Note Repeat action overwrote or conflicted with the Drum function selection");
        final var drumRibbonCommand = new de.mossgrabers.controller.ableton.push.command.pitchbend.TouchstripCommand (modelReference[0], surface);
        drumRibbonCommand.onPitchbend (0, 127);
        require (scaleModel[0].getDrumOffset () == 100 && musicalModel.scrollPosition[0] == 100,
            "Touch Strip Drum mode did not navigate to the highest 16-pad bank");
        drumRibbonCommand.onPitchbend (0, 64);
        require (scaleModel[0].getDrumOffset () == 52 && musicalModel.scrollPosition[0] == 52,
            "Touch Strip Drum mode did not navigate to the middle 16-pad bank");
        drumRibbonCommand.onPitchbend (0, 0);
        require (scaleModel[0].getDrumOffset () == 4 && musicalModel.scrollPosition[0] == 4,
            "Touch Strip Drum mode did not navigate to the lowest 16-pad bank");
        drumRibbonCommand.onPitchbend (0, 42);
        require (scaleModel[0].getDrumOffset () == 36 && musicalModel.scrollPosition[0] == 36,
            "Touch Strip Drum mode did not restore the default bank position");
        // Select refines navigation to one four-pad row. Shift is deliberately
        // not used here because Shift+Touch Strip opens the Ribbon menu.
        midi.device ().pressButton (VirtualPush1Device.SELECT);
        drumRibbonCommand.onPitchbend (0, 69);
        midi.device ().releaseButton (VirtualPush1Device.SELECT);
        require (scaleModel[0].getDrumOffset () == 56 && musicalModel.scrollPosition[0] == 56,
            "Select+Touch Strip Drum mode did not navigate by a single four-pad row");
        // Holding Shift must not silently switch to fine navigation.
        midi.device ().pressButton (VirtualPush1Device.SHIFT);
        drumRibbonCommand.onPitchbend (0, 69);
        midi.device ().releaseButton (VirtualPush1Device.SHIFT);
        require (scaleModel[0].getDrumOffset () == 56 && musicalModel.scrollPosition[0] == 56,
            "Shift+Touch Strip moved the Drum bank while opening the Ribbon menu");
        // Session crossfade keeps its original priority even when Drum is the
        // stored Ribbon preference.
        viewManager.setActive (Views.SESSION);
        final java.lang.reflect.Field ribbonValueField = PushControlSurface.class.getDeclaredField ("ribbonValue");
        ribbonValueField.setAccessible (true);
        drumRibbonCommand.onPitchbend (0, 96);
        require (ribbonValueField.getInt (surface) == 96,
            "Drum Ribbon preference incorrectly intercepted Session crossfade feedback");
        // The configured Drum function must be inert outside the classic Drum
        // view: it must not change the bank or route to an unrelated function.
        viewManager.setActive (Views.PLAY);
        drumRibbonCommand.onPitchbend (0, 127);
        require (scaleModel[0].getDrumOffset () == 56 && musicalModel.scrollPosition[0] == 56,
            "Touch Strip Drum mode changed the bank while another view was active");
        viewManager.setActive (Views.DRUM);

        // Restore the original second-track context before the stale-selection
        // regression, whose purpose is to test that track's pad snapshot.
        mixerModel.selectTrack (2);
        for (final long delay: new long [] { 1, 8, 16, 24, 50, 64, 120, 128, 250 })
            drainScheduled (state, delay);

        // A selected=true notification may precede the selected-item cache
        // update. The view must reconcile after the host has committed it.
        drumView.setSelectedPad (13);
        mixerModel.selectTrackWithStaleSelection (1);
        drainScheduled (state, 1);
        require (drumSelectedPadField.getInt (drumView) == 11,
            "Drum did not restore track A after a stale selected-item callback");
        drumView.setSelectedPad (9);
        mixerModel.selectTrackWithStaleSelection (2);
        drainScheduled (state, 1);
        require (drumSelectedPadField.getInt (drumView) == 13,
            "Drum did not restore track B after a stale selected-item callback");
        mixerModel.selectTrackWithStaleSelection (1);
        drainScheduled (state, 1);
        require (drumSelectedPadField.getInt (drumView) == 9,
            "Drum did not save track A after a stale selected-item callback");
        mixerModel.selectTrackWithStaleSelection (2);
        drainScheduled (state, 1);
        require (drumSelectedPadField.getInt (drumView) == 13,
            "Drum did not return to track B after stale callback reconciliation");

        // Give the third track the same Drum preference so track selection
        // does not legitimately deactivate this follow-selection view.
        viewManager.setPreferredView (3, Views.DRUM);
        // Seed a third track, return to B, then issue several real track
        // selections before draining the host queue. The coalesced callback
        // must restore only the final selection, without assigning B's pad to
        // an intermediate track or losing C's saved state.
        mixerModel.selectTrack (3);
        drainScheduled (state, 1);
        drumView.setSelectedPad (37);
        mixerModel.selectTrack (2);
        drainScheduled (state, 1);
        require (drumSelectedPadField.getInt (drumView) == 13,
            "Drum did not restore track B before rapid-selection regression");
        mixerModel.selectTrack (1);
        mixerModel.selectTrack (2);
        mixerModel.selectTrack (3);
        drainScheduled (state, 1);
        require (mixerModel.selectedTrack == 3 && drumSelectedPadField.getInt (drumView) == 37,
            "Drum did not coalesce rapid A -> B -> C track changes to the final track");

        require (viewManager.isActive (Views.DRUM),
            "Changing tracks while Drum is active unexpectedly changed the active view");

        // Restore the normal preferred view for the legacy Drum64
        // activation/deactivation regression below.
        viewManager.setPreferredView (0, Views.PLAY);
        viewManager.setPreferredView (2, Views.PLAY);
        viewManager.setPreferredView (3, Views.PLAY);
        // Start on track 2 so the following selection of track 3 is a real
        // selected-item transition. Re-selecting the already-selected track
        // does not emit a host callback and cannot exercise preferred-view
        // switching.
        mixerModel.selectTrack (2);
        drainScheduled (state, 1);
        require (mixerModel.selectedTrack == 2,
            "Drum64 state regression did not establish its initial track");
        // Keep navigation context enabled so Drum64 remains active while its
        // selected track changes; this exercises the observer path directly.
        viewManager.setActive (Views.DRUM64);
        drainScheduled (state, 1);
        final java.lang.reflect.Method drum64RangeText = drum64View.getClass ().getSuperclass ().getDeclaredMethod ("getDrumRangeText");
        drum64RangeText.setAccessible (true);
        require (musicalModel.scrollPosition[0] == 36,
            "Drum64 did not start at the C1 bank position");
        require ((Scales.formatDrumNote (36) + " to " + Scales.formatDrumNote (99)).equals (drum64RangeText.invoke (drum64View)),
            "Drum64 default LCD range did not match the first 64-note pad bank");

        // Drum64: octave, selected pad and the actual bank scroll position must
        // be restored independently for two tracks.
        final java.lang.reflect.Field drum64OctaveField = drum64View.getClass ().getSuperclass ().getDeclaredField ("drumOctave");
        drum64OctaveField.setAccessible (true);
        drum64View.onOctaveUp (ButtonEvent.DOWN);
        selectedPadField.setInt (drum64View, 21);
        require (musicalModel.scrollPosition[0] == 52,
            "Drum64 octave-up did not move the bank by one 16-pad block");
        require ((Scales.formatDrumNote (52) + " to " + Scales.formatDrumNote (115)).equals (drum64RangeText.invoke (drum64View)),
            "Drum64 LCD range did not follow its actual 16-pad bank offset");
        mixerModel.selectTrack (3);
        drainScheduled (state, 1);
        require (viewManager.isActive (Views.PLAY),
            "Selecting a track did not leave Drum64 for the configured preferred note view");
        viewManager.setActive (Views.DRUM64);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 0 && selectedPadField.getInt (drum64View) == 0,
            "Drum64 first visit did not start from its default track state");
        selectedPadField.setInt (drum64View, 5);
        mixerModel.selectTrack (2);
        drainScheduled (state, 1);
        require (viewManager.isActive (Views.PLAY),
            "Selecting another track did not leave Drum64 before restoring its state");
        viewManager.setActive (Views.DRUM64);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 1 && selectedPadField.getInt (drum64View) == 21,
            "Drum64 did not restore track 1 octave and selected pad on reactivation");
        require (musicalModel.scrollPosition[0] == 52,
            "Drum64 did not reconcile the pad-bank scroll position with the restored octave");
        mixerModel.selectTrack (3);
        drainScheduled (state, 1);
        require (viewManager.isActive (Views.PLAY),
            "Selecting the previously visited track did not leave Drum64 before restoration");
        viewManager.setActive (Views.DRUM64);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 0 && selectedPadField.getInt (drum64View) == 5,
            "Drum64 did not restore track 2 octave and selected pad on reactivation");
        require (musicalModel.scrollPosition[0] == 36,
            "Drum64 did not scroll back to track 2's restored octave");

        // An inactive Drum64 observer must not overwrite the active view's pad
        // mapping or move the shared drum bank when the selected track changes.
        viewManager.setPreferredView (4, Views.DRUM);
        viewManager.setActive (Views.DRUM);
        drum64OctaveField.setInt (drum64View, 1);
        selectedPadField.setInt (drum64View, 27);
        musicalModel.scrollPosition[0] = 52;
        mixerModel.selectTrack (4);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 1 && selectedPadField.getInt (drum64View) == 27,
            "Inactive Drum64 observer changed its local state on track selection");
        require (musicalModel.scrollPosition[0] == 36,
            "Active classic Drum view did not keep Bitwig's bank aligned with its Scales offset");
        viewManager.setActive (Views.DRUM64);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 0 && selectedPadField.getInt (drum64View) == 0,
            "Drum64 did not restore the newly selected track when reactivated");
        require (musicalModel.scrollPosition[0] == 36,
            "Drum64 did not reconcile the pad bank on reactivation");
        viewManager.setPreferredView (4, Views.DRUM64);
        viewManager.setPreferredView (5, Views.DRUM64);
        viewManager.setPreferredView (6, Views.PLAY);
        viewManager.setPreferredView (7, Views.DRUM64);

        // While Drum64 stays active, save the outgoing track snapshot on the
        // incoming selected-track callback, not on a delayed stale slot index.
        viewManager.setPreferredView (0, Views.DRUM64);
        drum64View.onOctaveUp (ButtonEvent.DOWN);
        selectedPadField.setInt (drum64View, 27);
        require (musicalModel.scrollPosition[0] == 52,
            "Drum64 octave-up did not move the bank before active-track persistence");
        mixerModel.selectTrack (5);
        drainScheduled (state, 1);
        require (viewManager.isActive (Views.DRUM64),
            "Direct track change unexpectedly deactivated Drum64");
        require (drum64View.getDrumOctave () == 0 && selectedPadField.getInt (drum64View) == 0,
            "Drum64 did not load the defaults for a first-visit track while remaining active");
        selectedPadField.setInt (drum64View, 9);
        mixerModel.selectTrack (4);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 1 && selectedPadField.getInt (drum64View) == 27,
            "Drum64 did not restore the previous track state during an active-view track change");
        require (musicalModel.scrollPosition[0] == 52,
            "Drum64 did not restore the outgoing track's bank position during an active-view change");
        mixerModel.selectTrack (5);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 0 && selectedPadField.getInt (drum64View) == 9,
            "Drum64 did not save the selected pad on a direct active-view track change");

        // The selected-item cache may still describe the old track while the
        // selected=true notification is delivered. Reconcile only after the
        // host state is committed, and coalesce rapid A -> B -> C changes.
        mixerModel.selectTrackWithStaleSelection (4);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 1 && selectedPadField.getInt (drum64View) == 27
                && musicalModel.scrollPosition[0] == 52,
            "Drum64 did not restore track 4 after a stale selected-item callback");
        mixerModel.selectTrackWithStaleSelection (5);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 0 && selectedPadField.getInt (drum64View) == 9
                && musicalModel.scrollPosition[0] == 36,
            "Drum64 did not restore track 5 after a stale selected-item callback");
        // Seed track 7 explicitly because the earlier pad-mapping test may
        // already have visited it; do not assume an unvisited default snapshot.
        mixerModel.selectTrackWithStaleSelection (7);
        drainScheduled (state, 1);
        selectedPadField.setInt (drum64View, 0);
        mixerModel.selectTrackWithStaleSelection (5);
        drainScheduled (state, 1);
        mixerModel.selectTrackWithStaleSelection (6);
        mixerModel.selectTrackWithStaleSelection (7);
        drainScheduled (state, 1);
        require (mixerModel.selectedTrack == 7 && viewManager.isActive (Views.DRUM64)
                && drum64View.getDrumOctave () == 0 && selectedPadField.getInt (drum64View) == 0
                && musicalModel.scrollPosition[0] == 36,
            "Drum64 did not coalesce rapid track changes to the final selected track"
                + " (selectedTrack=" + mixerModel.selectedTrack
                + ", active=" + viewManager.isActive (Views.DRUM64)
                + ", octave=" + drum64View.getDrumOctave ()
                + ", pad=" + selectedPadField.getInt (drum64View)
                + ", bank=" + musicalModel.scrollPosition[0] + ")");
        mixerModel.selectTrackWithStaleSelection (4);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == 1 && selectedPadField.getInt (drum64View) == 27
                && musicalModel.scrollPosition[0] == 52,
            "Drum64 lost track 4's state after rapid track changes");
        // Track 6 may also have been visited by earlier mapping coverage.
        // Keep Drum64 active while seeding its known state.
        viewManager.setPreferredView (6, Views.DRUM64);
        mixerModel.selectTrackWithStaleSelection (6);
        drainScheduled (state, 1);
        while (drum64View.getDrumOctave () > 0)
            drum64View.onOctaveDown (ButtonEvent.DOWN);
        while (drum64View.getDrumOctave () < 0)
            drum64View.onOctaveUp (ButtonEvent.DOWN);
        drum64View.onOctaveDown (ButtonEvent.DOWN);
        drum64View.onOctaveDown (ButtonEvent.DOWN);
        selectedPadField.setInt (drum64View, 11);
        require (drum64View.getDrumOctave () == -2 && musicalModel.scrollPosition[0] == 4,
            "Drum64 octave-down did not move the bank to the lowest supported block");
        require ((Scales.formatDrumNote (4) + " to " + Scales.formatDrumNote (67)).equals (drum64RangeText.invoke (drum64View)),
            "Drum64 lower-bound LCD range did not match the actual bank offset");
        mixerModel.selectTrackWithStaleSelection (4);
        drainScheduled (state, 1);
        viewManager.setPreferredView (6, Views.PLAY);

        // A scheduled reconciliation from an active view must not mutate it
        // after that view has been deactivated.
        mixerModel.selectTrackWithStaleSelection (6);
        viewManager.setActive (Views.PLAY);
        drainScheduled (state, 1);
        require (musicalModel.scrollPosition[0] == 52,
            "A stale Drum64 reconciliation changed the shared bank after deactivation");
        viewManager.setActive (Views.DRUM64);
        drainScheduled (state, 1);
        require (drum64View.getDrumOctave () == -2 && selectedPadField.getInt (drum64View) == 11
                && musicalModel.scrollPosition[0] == 4,
            "Drum64 did not restore the negative octave and bank position after reactivation");
        navigationContext = false;

        drum64View.drawGrid ();
        setup.flush ();
        drainScheduled (state, 1);
        hardware.flush ();
        // Chords 2 must preserve all eight upstream chord-extension rows while
        // raising only each playable root by one octave. Compare actual chord-tone
        // MIDI messages emitted through the production view bindings.
        final ChordsView chordsView = (ChordsView) viewManager.get (Views.CHORDS);
        final Chords2View chords2View = (Chords2View) viewManager.get (Views.CHORDS_2);
        scaleModel[0].setChromatic (true);
        scaleModel[0].setScaleOffsetByName ("C");
        final int [] chordPadNotes = new int [8];
        final int [] standardRoots = new int [8];
        final int [][][] standardChordEvents = new int [8][][];
        viewManager.setActive (Views.CHORDS);
        chordsView.updateNoteMapping ();
        drainScheduled (state, 100);
        drainScheduled (state, 6);
        for (int row = 0; row < 8; row++)
        {
            chordPadNotes[row] = 36 + row * 8;
            standardRoots[row] = chordsView.getKeyManager ().map (chordPadNotes[row]);
            require (standardRoots[row] >= 0 && standardRoots[row] <= 127,
                "Reference Chords row " + row + " produced an invalid MIDI root: " + standardRoots[row]);
            final int start = midi.rawInputOutput ().size ();
            midi.device ().pressPad (row, 0, 100);
            midi.device ().releasePad (row, 0);
            final List<int []> output = midi.rawInputOutput ();
            standardChordEvents[row] = output.subList (start, output.size ()).toArray (int [][]::new);
            require (standardChordEvents[row].length > 0,
                "Reference Chords row " + row + " emitted no chord-tone MIDI events");
        }

        final int invalidChordEventsBefore = midi.rawInputOutput ().size ();
        chordsView.onGridNote (35, 100);
        chordsView.onGridNote (100, 100);
        chordsView.onGridNote (36, 128);
        require (midi.rawInputOutput ().size () == invalidChordEventsBefore,
            "Chords view accepted an out-of-range pad or velocity and emitted MIDI");

        viewManager.setActive (Views.CHORDS_2);
        chords2View.updateNoteMapping ();
        drainScheduled (state, 100);
        drainScheduled (state, 6);
        for (int row = 0; row < 8; row++)
        {
            final int originalRoot = standardRoots[row];
            final int expectedRoot = originalRoot <= 115 ? originalRoot + 12 : originalRoot;
            final int raisedRoot = chords2View.getKeyManager ().map (chordPadNotes[row]);
            require (raisedRoot == expectedRoot,
                "Chords 2 row " + row + " violated its MIDI-safe octave rule: base="
                    + originalRoot + " expected=" + expectedRoot + " actual=" + raisedRoot);
            final int start = midi.rawInputOutput ().size ();
            midi.device ().pressPad (row, 0, 100);
            midi.device ().releasePad (row, 0);
            final List<int []> output = midi.rawInputOutput ();
            final int [][] invertedChordEvents = output.subList (start, output.size ()).toArray (int [][]::new);
            final Set<Integer> standardPitches = midiNotePitches (standardChordEvents[row], true);
            final Set<Integer> chordOn = midiNotePitches (invertedChordEvents, true);
            final Set<Integer> chordOff = midiNotePitches (invertedChordEvents, false);
            require (chordOn.size () > standardPitches.size (),
                "Chords 2 row " + row + " did not add its enriched chord tones");
            require (chordOn.equals (chordOff),
                "Chords 2 row " + row + " note-off did not release the exact enriched voicing");
        }

        // Exercise all eight columns of one row through real virtual MIDI.
        // The first four select all inversions; the second four add drop-2/3.
        final Set<String> columnVoicings = new java.util.HashSet<> ();
        for (int column = 0; column < 8; column++)
        {
            final int start = midi.rawInputOutput ().size ();
            midi.device ().pressPad (0, column, 100);
            midi.device ().releasePad (0, column);
            final int [][] events = midi.rawInputOutput ().subList (start, midi.rawInputOutput ().size ()).toArray (int [][]::new);
            final Set<Integer> on = midiNotePitches (events, true);
            final Set<Integer> off = midiNotePitches (events, false);
            require (on.size () >= 3, "Chords 2 column " + column + " did not emit its enriched voicing");
            require (on.equals (off), "Chords 2 column " + column + " note-off did not match note-on pitches");
            columnVoicings.add (on.toString ());
        }
        require (columnVoicings.size () == 8,
            "Chords 2 did not produce eight distinct scale-root/inversion/drop voicings across the row");

        // Non-Push notes can reach the view through generic MIDI dispatch. They
        // must be rejected before the inherited eight-row chord lookup.
        final int beforeInvalidNotes = midi.rawInputOutput ().size ();
        chords2View.onGridNote (35, 100);
        chords2View.onGridNote (100, 100);
        require (midi.rawInputOutput ().size () == beforeInvalidNotes,
            "Chords 2 emitted MIDI for notes outside the physical Push 1 pad range");

        // Program Change is a Push 1-specific pad view. Verify both
        // 64-program halves and the bank-select MIDI event on the production
        // view path; a registered/rendered view alone is not functional proof.
        final PrgChangeView programChangeView = (PrgChangeView) viewManager.get (Views.PRG_CHANGE);
        viewManager.setActive (Views.PRG_CHANGE);
        int programEventStart = midi.rawInputOutput ().size ();
        programChangeView.onGridNote (35, 100);
        programChangeView.onGridNote (100, 100);
        programChangeView.onGridNote (36, 128);
        require (midi.rawInputOutput ().size () == programEventStart,
            "Program Change view emitted an invalid program for an out-of-range pad or velocity");
        programChangeView.onGridNote (36, 100);
        List<int []> programEvents = midi.rawInputOutput ();
        require (programEvents.size () == programEventStart + 1
                && Arrays.equals (programEvents.get (programEventStart),
                    new int [] { MidiConstants.CMD_PROGRAM_CHANGE, 0, 0 }),
            "Program Change view did not send program 0 for the first pad");
        programEventStart = programEvents.size ();
        programChangeView.onGridNote (99, 100);
        programEvents = midi.rawInputOutput ();
        require (programEvents.size () == programEventStart + 1
                && Arrays.equals (programEvents.get (programEventStart),
                    new int [] { MidiConstants.CMD_PROGRAM_CHANGE, 63, 0 }),
            "Program Change view did not map the last pad of bank 0 to program 63");

        programEventStart = programEvents.size ();
        programChangeView.onButton (ButtonID.SCENE2, ButtonEvent.DOWN, 127);
        programEvents = midi.rawInputOutput ();
        require (programEvents.size () == programEventStart + 2
                && Arrays.equals (programEvents.get (programEventStart),
                    new int [] { MidiConstants.CMD_CC, 32, 1 })
                && Arrays.equals (programEvents.get (programEventStart + 1),
                    new int [] { MidiConstants.CMD_PROGRAM_CHANGE, 63, 0 }),
            "Program Change view did not select bank 1 and re-assert the current program");
        programEventStart = programEvents.size ();
        programChangeView.onButton (ButtonID.SCENE2, ButtonEvent.DOWN, 127);
        programChangeView.onGridNote (36, 100);
        programEvents = midi.rawInputOutput ();
        require (programEvents.size () == programEventStart + 1
                && Arrays.equals (programEvents.get (programEventStart),
                    new int [] { MidiConstants.CMD_PROGRAM_CHANGE, 64, 0 }),
            "Program Change view did not map the alternate bank's first pad to program 64");

        // Raindrops inherits generic MIDI note arithmetic from DrivenByMoss.
        // Verify out-of-grid notes and invalid velocities cannot mutate the clip.
        final RaindropsView raindropsView = (RaindropsView) viewManager.get (Views.RAINDROPS);
        final boolean previousCanHoldNotes = musicalModel.canHoldNotes ();
        musicalModel.setCanHoldNotes (true);
        viewManager.setActive (Views.RAINDROPS);
        drainScheduled (state, 6);
        raindropsView.updateControlSurface ();
        require (raindropsView.isActive (), "Raindrops view did not become active on a note-capable track");
        // Start from a known-empty mapped row so the valid pad must generate
        // a fresh sequence rather than depending on earlier test scenarios.
        musicalModel.noteClip ().clearRow (0, raindropsView.getKeyManager ().map (0));
        final int clearRowsBeforeInvalidRaindrops = musicalModel.clearRowCalls;
        final int stepsBeforeValidRaindrops = musicalModel.setStepCalls;
        raindropsView.onGridNote (35, 100);
        raindropsView.onGridNote (100, 100);
        raindropsView.onGridNote (36, 0);
        raindropsView.onGridNote (36, 128);
        require (musicalModel.clearRowCalls == clearRowsBeforeInvalidRaindrops,
            "Raindrops mutated the note clip for an invalid Push pad or velocity");
        raindropsView.onGridNote (36, 100);
        require (musicalModel.clearRowCalls == clearRowsBeforeInvalidRaindrops + 1,
            "Raindrops rejected a valid first Push 1 pad note");
        require (musicalModel.setStepCalls > stepsBeforeValidRaindrops
                && musicalModel.lastToggle != null
                && musicalModel.lastToggle.getNote () == raindropsView.getKeyManager ().map (0),
            "Raindrops did not write the valid pad's mapped note into the clip");
        musicalModel.setCanHoldNotes (previousCanHoldNotes);
        raindropsView.updateControlSurface ();

        // Render every Push 1 view through the production ViewManager and
        // LCD output path. The setup command matrix below executes bindings;
        // this pass additionally forces each view to compose its live display.
        final Views [] allPushViews =
        {
            Views.PLAY,
            Views.CHORDS,
            Views.CHORDS_2,
            Views.PIANO,
            Views.PRG_CHANGE,
            Views.CLIP_LENGTH,
            Views.COLOR,
            Views.SESSION,
            Views.SEQUENCER,
            Views.POLY_SEQUENCER,
            Views.DRUM,
            Views.DRUM4,
            Views.DRUM8,
            Views.RAINDROPS,
            Views.SCENE_PLAY,
            Views.DRUM64
        };
        final int [][] padModifierCombinations =
        {
            { VirtualPush1Device.SHIFT },
            { VirtualPush1Device.SELECT },
            { VirtualPush1Device.DUPLICATE },
            { VirtualPush1Device.MUTE },
            { VirtualPush1Device.SHIFT, VirtualPush1Device.SELECT },
            { VirtualPush1Device.DUPLICATE, VirtualPush1Device.SELECT },
            { VirtualPush1Device.MUTE, VirtualPush1Device.SELECT },
            { VirtualPush1Device.SHIFT, VirtualPush1Device.DUPLICATE },
            { VirtualPush1Device.SHIFT, VirtualPush1Device.MUTE }
        };
        int viewIndex = 0;
        for (final Views viewID: allPushViews)
        {
            require (viewManager.get (viewID) != null, "Registered Push view is missing: " + viewID);
            viewManager.setActive (viewID);
            drainScheduled (state, 8);
            setup.flush ();
            hardware.flush ();

            // Verify the complete output wiring, not only the in-memory
            // LightInfo: every active-view pad state must reach the Push 1
            // hardware channel and any blink overlay must remain separate.
            for (int note = VirtualPush1Device.PAD_FIRST_NOTE;
                    note < VirtualPush1Device.PAD_FIRST_NOTE + VirtualPush1Device.PAD_COUNT; note++)
                surface.getPadGrid ().sendState (note);
            hardware.flush ();
            for (int note = VirtualPush1Device.PAD_FIRST_NOTE;
                    note < VirtualPush1Device.PAD_FIRST_NOTE + VirtualPush1Device.PAD_COUNT; note++)
            {
                final var light = surface.getPadGrid ().getLightInfo (note);
                final int expectedColor = Math.max (0, light.getColor ());
                require (midi.device ().getNoteLedValue (note, 0) == expectedColor,
                    "View " + viewID + " pad " + note + " LED palette value was not sent on Push 1 channel 1");
                final int blinkColor = light.getBlinkColor ();
                if (blinkColor > 0 && blinkColor < 128)
                {
                    final int blinkChannel = light.isFast () ? 14 : 10;
                    require (midi.device ().getNoteLedValue (note, blinkChannel) == blinkColor,
                        "View " + viewID + " pad " + note + " blink overlay was cross-wired");
                }
            }
            for (int cc = 0; cc < 128; cc++)
                if (midi.device ().getCCLedChannel (cc) >= 0)
                {
                    require (midi.device ().getCCLedChannel (cc) == 0,
                        "View " + viewID + " button LED CC " + cc + " was sent on a non-Push-1 channel");
                    final boolean paletteRow = cc >= 20 && cc <= 27
                        || cc >= 36 && cc <= 43 || cc >= 102 && cc <= 109;
                    if (!paletteRow)
                        require (midi.device ().getCCLedValue (cc, 0) <= 6,
                            "View " + viewID + " monochrome button CC " + cc
                                + " received an RGB/static-row palette value instead of a 0–6 button state");
                }
            for (int row = 0; row < 4; row++)
                require (midi.device ().getLcdRow (row).length () == Push1DisplayLayout.COLUMNS,
                    "View " + viewID + " did not produce a complete Push 1 LCD row " + row);

            // Cross every physical pad address with every packaged view. The
            // deterministic velocity/pressure pattern explores distinct input
            // values while ensuring each press is paired with a real release.
            for (int note = 36; note <= 99; note++)
            {
                final int padIndex = note - 36;
                final int padRow = padIndex / 8;
                final int padColumn = padIndex % 8;
                final int velocity = 1 + note * 37 % 127;
                final int pressure = 1 + note * 17 % 127;
                midi.device ().pressPad (padRow, padColumn, velocity);
                midi.device ().pressPadPressure (padRow, padColumn, pressure);
                midi.device ().releasePad (padRow, padColumn);
                require (!midi.device ().isPadPressed (padRow, padColumn),
                    "View " + viewID + " left physical pad " + note + " stuck after release");
            }

            // Pairwise modifier exploration complements the setup test's
            // single-button sweep. Re-enter the view for each combination,
            // then exercise a deterministic pad/pressure/release sequence.
            for (int comboIndex = 0; comboIndex < padModifierCombinations.length; comboIndex++)
            {
                viewManager.setActive (viewID);
                final int padIndex = (viewIndex * 13 + comboIndex * 17) % 64;
                final int padRow = padIndex / 8;
                final int padColumn = padIndex % 8;
                for (final int modifier: padModifierCombinations[comboIndex])
                    midi.device ().pressButton (modifier);
                midi.device ().pressPad (padRow, padColumn, 1 + (padIndex * 29 + comboIndex * 7) % 127);
                midi.device ().pressPadPressure (padRow, padColumn, (padIndex * 11 + comboIndex * 13) % 128);
                midi.device ().releasePad (padRow, padColumn);
                for (int modifierIndex = padModifierCombinations[comboIndex].length - 1; modifierIndex >= 0; modifierIndex--)
                {
                    final int modifier = padModifierCombinations[comboIndex][modifierIndex];
                    midi.device ().releaseButton (modifier);
                    require (!midi.device ().isButtonPressed (modifier),
                        "Modifier CC " + modifier + " remained pressed after pairwise interaction");
                }
                require (!midi.device ().isPadPressed (padRow, padColumn),
                    "View " + viewID + " left a pad held after modifier combination " + comboIndex);
            }
            viewIndex++;
        }

        // Seeded state-machine exploration: unlike the hand-authored examples
        // above, these scenarios mix real MIDI controls in different orders,
        // hold modifiers across pad actions, advance virtual button time, and
        // exercise every packaged view. Each seed is printed on failure so the
        // exact sequence can be replayed and minimized.
        final int [] fuzzButtonCCs = {
            3, 9, 20, 21, 22, 23, 24, 25, 26, 27, 28, 29,
            36, 37, 38, 39, 40, 41, 42, 43,
            44, 45, 46, 47, 48, 49, 50, 51, 52, 53, 54, 55, 56, 57, 58, 59, 60, 61, 62, 63,
            64, 69, 85, 86, 87, 88, 89, 90, 102, 103, 104, 105, 106, 107, 108, 109,
            110, 111, 112, 113, 114, 115, 116, 117, 118, 119
        };
        final int [] fuzzModifiers = {
            VirtualPush1Device.SHIFT, VirtualPush1Device.SELECT,
            VirtualPush1Device.DUPLICATE, VirtualPush1Device.MUTE,
            VirtualPush1Device.DELETE, VirtualPush1Device.STOP
        };
        final long fuzzBaseSeed = 0x505553483146555AL;
        final String replaySeedProperty = System.getProperty ("push1.fuzz.seed");
        final List<Long> fuzzSeeds = new java.util.ArrayList<> ();
        if (replaySeedProperty != null)
            fuzzSeeds.add (Long.decode (replaySeedProperty));
        else
        {
            // Keep four broad deterministic exploration seeds, then append every
            // historical failure promoted into the checked-in regression corpus.
            final int fuzzSeedCount = Integer.getInteger ("push1.fuzz.seeds", 16);
            if (fuzzSeedCount < 4 || fuzzSeedCount > 1024)
                throw new IllegalArgumentException ("push1.fuzz.seeds must be between 4 and 1024");
            for (int seedIndex = 0; seedIndex < fuzzSeedCount; seedIndex++)
                fuzzSeeds.add (fuzzBaseSeed + seedIndex * 0x9E3779B97F4A7C15L);
            final Path regressionCorpus = Path.of ("tests/scenarios/fuzz-seeds.txt");
            try
            {
                int lineNumber = 0;
                for (final String line: Files.readAllLines (regressionCorpus))
                {
                    lineNumber++;
                    final String value = line.split ("#", 2)[0].trim ();
                    if (value.isEmpty ())
                        continue;
                    final long seed;
                    try { seed = Long.decode (value); }
                    catch (final NumberFormatException error)
                    {
                        throw new IllegalStateException ("Invalid Push 1 regression seed at "
                            + regressionCorpus + ":" + lineNumber + ": " + value, error);
                    }
                    if (!fuzzSeeds.contains (seed))
                        fuzzSeeds.add (seed);
                }
            }
            catch (final IOException error)
            {
                throw new IllegalStateException ("Cannot read Push 1 regression corpus: "
                    + regressionCorpus, error);
            }
        }
        final int fuzzActionCount = Integer.getInteger ("push1.fuzz.actions", 256);
        if (fuzzActionCount < 64 || fuzzActionCount > 100000)
            throw new IllegalArgumentException ("push1.fuzz.actions must be between 64 and 100000");
        int fuzzedScenarios = 0;
        int fuzzedActions = 0;
        for (final long seed: fuzzSeeds)
        {
            final long [] randomState = { seed };
            for (final Views fuzzView: allPushViews)
            {
                final List<String> trace = new java.util.ArrayList<> ();
                try
                {
                    modes.setActive (Modes.TRACK);
                    viewManager.setActive (fuzzView);
                    drainScheduled (state, 8);
                    for (int actionIndex = 0; actionIndex < fuzzActionCount; actionIndex++)
                    {
                        // Fifteen action families include host track-selection callbacks,
                        // rapid mode churn and command bursts.
                        final int action = nextScenarioInt (randomState, 15);
                        final int row = nextScenarioInt (randomState, 8);
                        final int column = nextScenarioInt (randomState, 8);
                        final int pad = 36 + row * 8 + column;
                        switch (action)
                        {
                            case 0, 1 -> {
                                final int modifier = fuzzModifiers[nextScenarioInt (randomState, fuzzModifiers.length)];
                                final boolean chord = action == 1;
                                if (chord)
                                    midi.device ().pressButton (modifier);
                                midi.device ().pressPad (row, column, 1 + nextScenarioInt (randomState, 127));
                                midi.device ().pressPadPressure (row, column, nextScenarioInt (randomState, 128));
                                advanceButtonTime (state, nextScenarioInt (randomState, 420));
                                midi.device ().releasePad (row, column);
                                if (chord)
                                    midi.device ().releaseButton (modifier);
                                trace.add ((chord ? "chord+" + modifier + " " : "") + "pad " + pad);
                            }
                            case 2 -> {
                                final int encoder = nextScenarioInt (randomState, 9);
                                final int delta = nextScenarioInt (randomState, 127) - 63;
                                midi.device ().turnEncoderBy (encoder, delta);
                                trace.add ("encoder " + encoder + " delta " + delta);
                            }
                            case 3 -> {
                                final int encoder = nextScenarioInt (randomState, 2);
                                final int delta = nextScenarioInt (randomState, 127) - 63;
                                midi.device ().turnSmallEncoderBy (encoder, delta);
                                trace.add ("small encoder " + encoder + " delta " + delta);
                            }
                            case 4 -> {
                                final int encoder = nextScenarioInt (randomState, 11);
                                if (encoder < 9)
                                {
                                    midi.device ().touchEncoder (encoder, true);
                                    midi.device ().turnEncoderBy (encoder, nextScenarioInt (randomState, 15) - 7);
                                    midi.device ().touchEncoder (encoder, false);
                                }
                                else
                                {
                                    midi.device ().touchSmallEncoder (encoder - 9, true);
                                    midi.device ().turnSmallEncoderBy (encoder - 9, nextScenarioInt (randomState, 15) - 7);
                                    midi.device ().touchSmallEncoder (encoder - 9, false);
                                }
                                trace.add ("encoder touch " + encoder);
                            }
                            case 5 -> {
                                midi.device ().touchRibbon (true);
                                midi.device ().moveRibbon (nextScenarioInt (randomState, 16384));
                                midi.device ().touchRibbon (false);
                                trace.add ("ribbon");
                            }
                            case 6 -> {
                                final int arrow = new int [] {
                                    VirtualPush1Device.LEFT, VirtualPush1Device.RIGHT,
                                    VirtualPush1Device.UP, VirtualPush1Device.DOWN
                                }[nextScenarioInt (randomState, 4)];
                                midi.device ().tapButton (arrow);
                                trace.add ("arrow " + arrow);
                            }
                            case 7 -> {
                                final int navigation = nextScenarioInt (randomState, 2) == 0
                                    ? VirtualPush1Device.IN : VirtualPush1Device.OUT;
                                midi.device ().tapButton (navigation);
                                trace.add ("in/out " + navigation);
                            }
                            case 8 -> {
                                final int rowButton = nextScenarioInt (randomState, 2) == 0
                                    ? 20 + nextScenarioInt (randomState, 8)
                                    : 102 + nextScenarioInt (randomState, 8);
                                midi.device ().tapButton (rowButton);
                                trace.add ("row button " + rowButton);
                            }
                            case 9 -> {
                                final int modeButton = new int [] {
                                    VirtualPush1Device.NOTE, VirtualPush1Device.SESSION,
                                    VirtualPush1Device.DEVICE, VirtualPush1Device.BROWSE,
                                    VirtualPush1Device.TRACK, VirtualPush1Device.CLIP,
                                    VirtualPush1Device.VOLUME, VirtualPush1Device.PAN_SEND
                                }[nextScenarioInt (randomState, 8)];
                                midi.device ().tapButton (modeButton);
                                trace.add ("mode button " + modeButton);
                            }
                            case 10 -> {
                                final int transportButton = new int [] {
                                    VirtualPush1Device.PLAY, VirtualPush1Device.RECORD,
                                    VirtualPush1Device.NEW, VirtualPush1Device.METRONOME
                                }[nextScenarioInt (randomState, 4)];
                                midi.device ().tapButton (transportButton);
                                trace.add ("transport " + transportButton);
                            }
                            case 11 -> {
                                final int modifier = fuzzModifiers[nextScenarioInt (randomState, fuzzModifiers.length)];
                                midi.device ().pressButton (modifier);
                                advanceButtonTime (state, 300 + nextScenarioInt (randomState, 151));
                                midi.device ().releaseButton (modifier);
                                trace.add ("long modifier " + modifier);
                            }
                            case 12 -> {
                                // Rapid mode changes with interleaved commands before the next host flush.
                                final int[] rapidModes = {
                                    VirtualPush1Device.NOTE, VirtualPush1Device.SESSION,
                                    VirtualPush1Device.DEVICE, VirtualPush1Device.BROWSE,
                                    VirtualPush1Device.TRACK, VirtualPush1Device.CLIP,
                                    VirtualPush1Device.VOLUME, VirtualPush1Device.PAN_SEND
                                };
                                final int burstLength = 3 + nextScenarioInt (randomState, 6);
                                final List<Integer> burst = new java.util.ArrayList<> ();
                                for (int burstIndex = 0; burstIndex < burstLength; burstIndex++)
                                {
                                    final int modeButton = rapidModes[nextScenarioInt (randomState, rapidModes.length)];
                                    midi.device ().tapButton (modeButton);
                                    burst.add (modeButton);
                                    switch (nextScenarioInt (randomState, 4))
                                    {
                                        case 0 -> midi.device ().tapButton (VirtualPush1Device.IN);
                                        case 1 -> midi.device ().tapButton (VirtualPush1Device.OUT);
                                        case 2 -> midi.device ().turnEncoderBy (nextScenarioInt (randomState, 9),
                                            nextScenarioInt (randomState, 31) - 15);
                                        default -> midi.device ().tapButton (20 + nextScenarioInt (randomState, 8));
                                    }
                                }
                                trace.add ("rapid mode/command burst " + burst);
                            }
                            case 13 -> {
                                // Track selection is a host/model event rather than a
                                // Push MIDI control. Interleave it with pending view and
                                // command callbacks to exercise every view's lifecycle.
                                final int nextTrack = nextScenarioInt (randomState, 8);
                                mixerModel.selectTrack (nextTrack);
                                trace.add ("host track selection " + nextTrack);
                            }
                            default -> {
                                final int cc = fuzzButtonCCs[nextScenarioInt (randomState, fuzzButtonCCs.length)];
                                midi.device ().tapButton (cc);
                                trace.add ("button " + cc);
                            }
                        }
                        fuzzedActions++;
                        if ((actionIndex & 15) == 15)
                        {
                            setup.flush ();
                            hardware.flush ();
                            // Vary when delayed host callbacks are delivered.
                            switch (nextScenarioInt (randomState, 4))
                            {
                                case 0 -> drainScheduled (state, 1);
                                case 1 -> drainScheduled (state, 8);
                                case 2 -> drainScheduled (state, 73);
                                default -> drainScheduled (state, 100);
                            }
                            for (int lcdRow = 0; lcdRow < 4; lcdRow++)
                                require (midi.device ().getLcdRow (lcdRow).length () == Push1DisplayLayout.COLUMNS,
                                    "Fuzzer corrupted LCD row " + lcdRow + " in " + fuzzView);
                        }
                        // Preserve the complete 64-action trace so a failing
                        // generated sequence can be promoted without reconstruction.
                    }
                    for (int cc: fuzzButtonCCs)
                        require (!midi.device ().isButtonPressed (cc),
                            "Fuzzer left button CC " + cc + " held in " + fuzzView);
                    for (int note = 36; note <= 99; note++)
                        require (!midi.device ().isPadPressed ((note - 36) / 8, (note - 36) % 8),
                            "Fuzzer left pad note " + note + " held in " + fuzzView);
                    setup.flush ();
                    hardware.flush ();
                    drainScheduled (state, 1);
                    drainScheduled (state, 8);
                    drainScheduled (state, 73);
                    drainScheduled (state, 100);
                    require (state.errors.isEmpty (),
                        "Fuzzer caused Bitwig host errors in " + fuzzView + ": " + state.errors);
                    for (int lcdRow = 0; lcdRow < 4; lcdRow++)
                        require (midi.device ().getLcdRow (lcdRow).length () == Push1DisplayLayout.COLUMNS,
                            "Fuzzer left an incomplete LCD row " + lcdRow + " in " + fuzzView);
                    fuzzedScenarios++;
                }
                catch (final Throwable failure)
                {
                    writeGeneratedScenarioFailure (seed, fuzzView, trace, failure);
                    throw new AssertionError ("Generated Push 1 scenario failed: seed=" + seed
                        + ", view=" + fuzzView + ", actions=" + trace, failure);
                }
            }
        }
        require (fuzzedScenarios == fuzzSeeds.size () * allPushViews.length,
            "Generated scenario matrix did not cover every view and seed");
        require (fuzzedActions == fuzzedScenarios * fuzzActionCount,
            "Generated scenario matrix did not execute the configured action count per view/seed scenario");
        System.out.println ("Generated Push 1 interaction scenarios passed: " + fuzzedScenarios
            + " view/seed combinations across " + fuzzSeeds.size () + " seeds, "
            + fuzzedActions + " mixed actions at " + fuzzActionCount
            + " actions/scenario (including the permanent regression corpus).");

        // Reproduce the reported physical-button chain at high density. Keep
        // host callbacks pending across each burst so lifecycle work from one
        // mode can encounter subsequent mode selections before the next flush.
        final int [] reportedModeButtons = {
            VirtualPush1Device.VOLUME,
            VirtualPush1Device.PAN_SEND,
            VirtualPush1Device.TRACK,
            VirtualPush1Device.CLIP,
            VirtualPush1Device.DEVICE,
            VirtualPush1Device.BROWSE
        };
        for (int burst = 0; burst < 64; burst++)
        {
            for (final int button: reportedModeButtons)
                midi.device ().tapButton (button);
            if ((burst & 7) == 7)
            {
                setup.flush ();
                hardware.flush ();
                drainScheduled (state, 1);
            }
            require (state.errors.isEmpty (),
                "Rapid Volume/Pan/Track/Clip/Device/Browser switching reported host errors "
                    + "at burst " + burst + ": " + state.errors);
        }
        setup.flush ();
        hardware.flush ();
        drainScheduled (state, 100);
        require (state.errors.isEmpty (),
            "Rapid Volume/Pan/Track/Clip/Device/Browser switching left host errors: " + state.errors);

        musicalModel.setCanHoldNotes (false);
        viewManager.setActive (Views.PLAY);

        // Force every registered Push mode through the production display
        // refresh path as well. Modes not registered by the Push 1 setup are
        // skipped; the complete registered mode inventory is discovered from
        // the live manager rather than duplicated as a hand-maintained list.
        int renderedModes = 0;
        for (final Modes modeID: Modes.values ())
        {
            if (modes.get (modeID) == null)
                continue;
            modes.setActive (modeID);
            setup.flush ();
            hardware.flush ();
            for (int row = 0; row < 4; row++)
                require (midi.device ().getLcdRow (row).length () == Push1DisplayLayout.COLUMNS,
                    "Mode " + modeID + " did not preserve the complete Push 1 LCD row " + row);
            renderedModes++;
        }
        require (renderedModes > 0, "No registered Push 1 modes were exercised by the display matrix");
        modes.setActive (Modes.TRACK);

        // DrivenByMoss' own setup test traverses every registered view/mode
        // pair, presses every real bound button (down/long/up), and executes
        // each bound continuous and pitchbend command.
        final boolean [] matrixComplete = { false };
        setup.test (new TestCallback () {
            @Override public void startTesting () { }
            @Override public void endTesting () { matrixComplete[0] = true; }
        });
        drainScheduled (state, 100);
        require (matrixComplete[0], "Production view/mode command matrix did not finish");
        require (state.errors.isEmpty (), "Production mode matrix reported runtime errors: " + state.errors);

        // Exercise the complete Swing simulator in memory on every CI run.
        VirtualPush1Simulator.smoke (midi);

        if (args.length > 0 && "--gui".equals (args[0]))
            VirtualPush1Simulator.show (midi, setup::exit);
        else
            setup.exit ();
        if (!state.errors.isEmpty ())
            throw new AssertionError ("Virtual Bitwig host reported errors: " + state.errors);
        System.out.println ("Virtual Push 1 runtime passed: real PushControllerSetup initialized; "
            + "real mode/view/transport commands, Shift chords, pad aftertouch, encoder/touch/ribbon input and LED/LCD feedback passed.");
    }



    /**
     * Persist the complete failing generated scenario for local triage and CI
     * artifact upload. The report is intentionally separate from the passing
     * regression corpus; promote its seed after the defect is fixed.
     */
    private static void writeGeneratedScenarioFailure (final long seed, final Views view,
            final List<String> trace, final Throwable failure)
    {
        try
        {
            final Path reportDirectory = Path.of ("target/push1-failures");
            Files.createDirectories (reportDirectory);
            final Path report = reportDirectory.resolve (
                "seed-" + seed + "-view-" + view.name () + ".txt");
            final List<String> lines = new java.util.ArrayList<> ();
            lines.add ("seed=" + seed);
            lines.add ("view=" + view.name ());
            lines.add ("action_count=" + trace.size ());
            lines.add ("trace:");
            lines.addAll (trace);
            lines.add ("failure=" + failure);
            Files.write (report, lines);
        }
        catch (final IOException recordingFailure)
        {
            failure.addSuppressed (recordingFailure);
        }
    }

    private static int nextScenarioInt (final long [] state, final int bound)
    {
        if (bound <= 0)
            throw new IllegalArgumentException ("Scenario random bound must be positive");
        state[0] += 0x9E3779B97F4A7C15L;
        long value = state[0];
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        value ^= value >>> 31;
        return (int) Long.remainderUnsigned (value, bound);
    }

    /**
     * Stateful cursor-track/slot model for the Push 1 New command integration
     * tests. Slot search wraps within the visible page, and track playback is
     * deliberately independent from the selected slot's playback state.
     */

    /**
     * Stateful API-17 musical host model for the production Sequencer, Drum
     * and Drum64 views. Notes, step length, clip paging and drum-pad selection
     * are retained across real Push 1 MIDI events.
     */
    /**
     * Minimal but non-null API-17 marker bank. MarkerMode expects every bank
     * slot to return an IMarker proxy even when no marker exists in that slot.
     */
    private static final class MarkerModel
    {
        private final IMarker marker = (IMarker) Proxy.newProxyInstance (
            IMarker.class.getClassLoader (), new Class<?> [] { IMarker.class },
            (proxy, method, args) -> switch (method.getName ())
            {
                case "doesExist" -> false;
                case "getName" -> "";
                case "getPosition" -> 0.0;
                case "getColor" -> ColorEx.BLACK;
                default -> defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });

        private final IMarkerBank bank = (IMarkerBank) Proxy.newProxyInstance (
            IMarkerBank.class.getClassLoader (), new Class<?> [] { IMarkerBank.class },
            (proxy, method, args) -> switch (method.getName ())
            {
                case "getItem" -> this.marker;
                case "getPageSize" -> 8;
                case "getScrollPosition" -> 0;
                case "canScrollPageBackwards", "canScrollPageForwards" -> false;
                default -> defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });

        IMarkerBank bank () { return this.bank; }
    }


    private static final class MusicalModel
    {
        private final Map<String, StepState> steps = new java.util.HashMap<> ();
        private final Map<String, Boolean> muted = new java.util.HashMap<> ();
        private final Map<String, Double> durations = new java.util.HashMap<> ();
        private final boolean [] canHold = { false };
        private final int [] currentStep = { 5 };
        private final boolean [] clipExists = { true };
        private final int [] currentStepReads = { 0 };
        private final int [] editPage = { 0 };
        private final int [] pageBack = { 0 };
        private final int [] pageForward = { 0 };
        private final int [] selectedPad = { 0 };
        private final int [] scrollPosition = { 36 };
        private final boolean [] indication = { false };
        private final double [] stepLength = { 0.25 };
        private final double [] loopStart = { 0.0 };
        private final double [] loopLength = { 16.0 };
        private final int [] toggleCount = { 0 };
        private final int [] transpose = { 0 };
        private int clearRowCalls;
        private int setStepCalls;
        private NotePosition lastToggle;
        private final INoteClip noteClip;
        private final IDrumPad [] drumPads = new IDrumPad [64];
        private final IDrumPadBank drumPadBank;
        private final IDrumDevice drumDevice;

        MusicalModel ()
        {
            this.noteClip = (INoteClip) Proxy.newProxyInstance (
                INoteClip.class.getClassLoader (), new Class<?> [] { INoteClip.class },
                (proxy, method, args) -> {
                    switch (method.getName ())
                    {
                        case "doesExist": return this.clipExists[0];
                        case "getName": return "Virtual Push note clip";
                        case "getColor": return ColorEx.BLUE;
                        case "getNumRows", "getNumSteps": return 128;
                        case "getCurrentStep": this.currentStepReads[0]++; return this.currentStep[0];
                        case "getStepLength": return this.stepLength[0];
                        case "setStepLength": this.stepLength[0] = ((Number) args[0]).doubleValue (); return null;
                        case "getLoopStart": return this.loopStart[0];
                        case "setLoopStart": this.loopStart[0] = ((Number) args[0]).doubleValue (); return null;
                        case "getLoopLength": return this.loopLength[0];
                        case "setLoopLength": this.loopLength[0] = ((Number) args[0]).doubleValue (); return null;
                        case "getEditPage": return this.editPage[0];
                        case "scrollToPage": this.editPage[0] = (int) args[0]; return null;
                        case "scrollStepsPageBackwards": this.pageBack[0]++; this.editPage[0] = Math.max (0, this.editPage[0] - 1); return null;
                        case "scrollStepsPageForward": this.pageForward[0]++; this.editPage[0] = Math.min (7, this.editPage[0] + 1); return null;
                        case "getStep": return this.stepInfo ((NotePosition) args[0]);
                        case "toggleStep":
                        {
                            final NotePosition position = (NotePosition) args[0];
                            final String key = this.key (position);
                            final StepState previous = this.steps.getOrDefault (key, StepState.OFF);
                            this.steps.put (key, previous == StepState.OFF ? StepState.START : StepState.OFF);
                            this.lastToggle = new NotePosition (position);
                            this.toggleCount[0]++;
                            return null;
                        }
                        case "setStep":
                        {
                            this.setStepCalls++;
                            final NotePosition position = (NotePosition) args[0];
                            final String key = this.key (position);
                            this.steps.put (key, StepState.START);
                            // INoteClip.setStep(position, velocity, duration)
                            // persists the supplied duration in Bitwig. Keep the
                            // virtual host model faithful when that overload is used.
                            if (args.length > 2 && args[2] instanceof Number duration)
                                this.durations.put (key, duration.doubleValue ());
                            this.lastToggle = new NotePosition (position);
                            return null;
                        }
                        case "clearStep":
                            this.steps.remove (this.key ((NotePosition) args[0]));
                            return null;
                        case "updateStepMuteState":
                            this.muted.put (this.key ((NotePosition) args[0]), (boolean) args[1]);
                            return null;
                        case "updateStepDuration":
                            this.durations.put (this.key ((NotePosition) args[0]), ((Number) args[1]).doubleValue ());
                            return null;
                        case "clearRow":
                        {
                            this.clearRowCalls++;
                            final int note = (int) args[1];
                            this.steps.keySet ().removeIf (key -> key.endsWith (":" + note));
                            return null;
                        }
                        case "transpose": this.transpose[0] += (int) args[0]; return null;
                        case "setPlayRange": return null;
                        case "getLoopEnd": return this.loopStart[0] + this.loopLength[0];
                        case "getLength": return 32.0;
                        case "getStart": return 0.0;
                        default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                    }
                });

            for (int i = 0; i < this.drumPads.length; i++)
            {
                final int index = i;
                this.drumPads[i] = (IDrumPad) Proxy.newProxyInstance (
                    IDrumPad.class.getClassLoader (), new Class<?> [] { IDrumPad.class },
                    (proxy, method, args) -> {
                        switch (method.getName ())
                        {
                            case "doesExist", "isActivated": return true;
                            case "isMute", "isSolo", "isPlaying": return false;
                            case "isSelected": return this.selectedPad[0] == index;
                            case "getColor": return ColorEx.BLUE;
                            case "getIndex": return index;
                            case "getPosition": return this.scrollPosition[0] + index;
                            case "getName": return "Drum pad " + index;
                            case "getVolume": return 1.0;
                            case "select": this.selectedPad[0] = index; return null;
                            default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                        }
                    });
            }

            this.drumPadBank = (IDrumPadBank) Proxy.newProxyInstance (
                IDrumPadBank.class.getClassLoader (), new Class<?> [] { IDrumPadBank.class },
                (proxy, method, args) -> {
                    switch (method.getName ())
                    {
                        case "getItem": return this.drumPads[Math.max (0, Math.min (63, (int) args[0]))];
                        case "getPageSize": return 16;
                        case "getItemCount", "size": return this.drumPads.length;
                        case "getScrollPosition": return this.scrollPosition[0];
                        case "scrollTo": this.scrollPosition[0] = (int) args[0]; return null;
                        case "scrollForwards": this.scrollPosition[0]++; return null;
                        case "scrollBackwards": this.scrollPosition[0] = Math.max (0, this.scrollPosition[0] - 1); return null;
                        case "getSelectedItem": return Optional.of (this.drumPads[this.selectedPad[0]]);
                        case "hasSoloedPads", "hasMutedPads": return false;
                        case "setIndication": this.indication[0] = (boolean) args[0]; return null;
                        case "clearMute", "clearSolo": return null;
                        default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                    }
                });
            this.drumDevice = (IDrumDevice) Proxy.newProxyInstance (
                IDrumDevice.class.getClassLoader (), new Class<?> [] { IDrumDevice.class },
                (proxy, method, args) -> switch (method.getName ())
                {
                    case "doesExist", "hasDrumPads": yield true;
                    case "getDrumPadBank": yield this.drumPadBank;
                    case "getPosition": yield 0;
                    case "getName": yield "Virtual Drum Machine";
                    default: yield defaultValue (method.getReturnType (), method.getGenericReturnType ());
                });
        }

        private StepState stepState (final NotePosition position)
        {
            final String key = this.key (position);
            if (this.steps.containsKey (key))
                return this.steps.get (key);

            for (int sourceStep = position.getStep () - 1; sourceStep >= 0; sourceStep--)
            {
                final NotePosition source = new NotePosition (position);
                source.setStep (sourceStep);
                final String sourceKey = this.key (source);
                if (!this.steps.containsKey (sourceKey))
                    continue;

                if (this.steps.get (sourceKey) != StepState.START)
                    return StepState.OFF;

                final double duration = this.durations.getOrDefault (sourceKey, 0.25);
                final double elapsed = (position.getStep () - sourceStep) * this.stepLength[0];
                return elapsed < duration - 0.000001 ? StepState.CONTINUE : StepState.OFF;
            }
            return StepState.OFF;
        }

        private IStepInfo stepInfo (final NotePosition position)
        {
            final String key = this.key (position);
            return (IStepInfo) Proxy.newProxyInstance (
                IStepInfo.class.getClassLoader (), new Class<?> [] { IStepInfo.class },
                (proxy, method, args) -> switch (method.getName ())
                {
                    case "getState" -> this.stepState (position);
                    case "isMuted" -> this.muted.getOrDefault (key, false);
                    case "getDuration" -> this.durations.getOrDefault (key, 0.25);
                    case "getVelocity" -> 100.0;
                    case "getVelocitySpread", "getReleaseVelocity", "getPressure", "getTimbre", "getPan",
                         "getTranspose", "getGain", "getChance", "getRepeatCurve", "getRepeatVelocityCurve",
                         "getRepeatVelocityEnd" -> 0.0;
                    case "isChanceEnabled", "isOccurrenceEnabled", "isRecurrenceEnabled", "isRepeatEnabled" -> false;
                    case "getRecurrenceLength" -> 1;
                    case "getRecurrenceMask", "getRepeatCount" -> 0;
                    case "getFormattedRepeatCount" -> "0";
                    case "createCopy" -> this.stepInfo (position);
                    default -> defaultValue (method.getReturnType (), method.getGenericReturnType ());
                });
        }

        private String key (final NotePosition position)
        {
            return position.getChannel () + ":" + position.getStep () + ":" + position.getNote ();
        }

        INoteClip noteClip () { return this.noteClip; }
        IDrumDevice drumDevice () { return this.drumDevice; }
        void setCanHoldNotes (final boolean value) { this.canHold[0] = value; }
        boolean canHoldNotes () { return this.canHold[0]; }
        int toggleCount () { return this.toggleCount[0]; }
        NotePosition lastToggle () { return this.lastToggle == null ? new NotePosition () : new NotePosition (this.lastToggle); }
        int pageBackCount () { return this.pageBack[0]; }
        int pageForwardCount () { return this.pageForward[0]; }
        int editPage () { return this.editPage[0]; }
        void setEditPage (final int value) { this.editPage[0] = Math.max (0, Math.min (7, value)); }
        double stepLength () { return this.stepLength[0]; }
        void setCurrentStep (final int value) { this.currentStep[0] = value; }
        void setClipExists (final boolean value) { this.clipExists[0] = value; }
        int currentStepReadCount () { return this.currentStepReads[0]; }
    }

    /** Stateful clip implementation used to verify the production Push ClipMode. */
    private static final class ClipModel
    {
        private boolean exists;
        private boolean loopEnabled = true;
        private boolean shuffleEnabled;
        private boolean pinned;
        private double playStart;
        private double playEnd = 16;
        private double loopStart;
        private double loopLength = 16;
        private double accent = 0.5;
        private int playStartChanges;
        private int playEndChanges;
        private int loopStartChanges;
        private int loopLengthChanges;
        private int accentChanges;
        private int accentResetCount;
        private int duplicateContentCount;
        private int quantizeCount;
        private double lastQuantizeAmount = -1;
        private boolean lastPlayStartSlow;

        private final INoteClip clip = (INoteClip) Proxy.newProxyInstance (
            INoteClip.class.getClassLoader (), new Class<?> [] { INoteClip.class },
            (proxy, method, args) -> {
                switch (method.getName ())
                {
                    case "doesExist": return this.exists;
                    case "getColor": return ColorEx.BLUE;
                    case "setColor": return null;
                    case "getPlayStart": return this.playStart;
                    case "setPlayStart": this.playStart = ((Number) args[0]).doubleValue (); return null;
                    case "changePlayStart":
                        this.playStartChanges++;
                        this.lastPlayStartSlow = (boolean) args[1];
                        this.playStart += ((Number) args[0]).intValue () / 100.0;
                        return null;
                    case "getPlayEnd": return this.playEnd;
                    case "setPlayEnd": this.playEnd = ((Number) args[0]).doubleValue (); return null;
                    case "changePlayEnd":
                        this.playEndChanges++;
                        this.playEnd += ((Number) args[0]).intValue () / 100.0;
                        return null;
                    case "setPlayRange":
                        this.playStart = ((Number) args[0]).doubleValue ();
                        this.playEnd = ((Number) args[1]).doubleValue ();
                        return null;
                    case "getLoopStart": return this.loopStart;
                    case "setLoopStart": this.loopStart = ((Number) args[0]).doubleValue (); return null;
                    case "changeLoopStart":
                        this.loopStartChanges++;
                        this.loopStart += ((Number) args[0]).intValue () / 100.0;
                        return null;
                    case "getLoopLength": return this.loopLength;
                    case "setLoopLength": this.loopLength = ((Number) args[0]).doubleValue (); return null;
                    case "changeLoopLength":
                        this.loopLengthChanges++;
                        this.loopLength += ((Number) args[0]).intValue () / 100.0;
                        return null;
                    case "isLoopEnabled": return this.loopEnabled;
                    case "setLoopEnabled": this.loopEnabled = (boolean) args[0]; return null;
                    case "isShuffleEnabled": return this.shuffleEnabled;
                    case "setShuffleEnabled": this.shuffleEnabled = (boolean) args[0]; return null;
                    case "getFormattedAccent": return Math.round (this.accent * 100) + "%";
                    case "getAccent": return this.accent;
                    case "resetAccent": this.accent = 0.5; this.accentResetCount++; return null;
                    case "changeAccent":
                        this.accentChanges++;
                        this.accent = Math.max (0, Math.min (1, this.accent + ((Number) args[0]).intValue () / 1000.0));
                        return null;
                    case "isPinned": return this.pinned;
                    case "togglePinned": this.pinned = !this.pinned; return null;
                    case "getNumSteps": return 64;
                    case "duplicate": return null;
                    case "duplicateContent": this.duplicateContentCount++; return null;
                    case "quantize":
                        this.quantizeCount++;
                        this.lastQuantizeAmount = ((Number) args[0]).doubleValue ();
                        return null;
                    case "transpose": return null;
                    default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                }
            });

        IClip clip () { return this.clip; }
        void setExists (final boolean value) { this.exists = value; }
    }

    /** Stateful API-17 master track, project cue controls and audio-engine facade. */
    private static final class MasterModel
    {
        final MixerModel.ParameterState volume = new MixerModel.ParameterState ("Master Volume");
        final MixerModel.ParameterState pan = new MixerModel.ParameterState ("Master Pan");
        final MixerModel.ParameterState cueVolume = new MixerModel.ParameterState ("Cue Volume");
        final MixerModel.ParameterState cueMix = new MixerModel.ParameterState ("Cue Mix");
        boolean muted;
        boolean solo;
        boolean recArmed;
        boolean engineActive = true;
        boolean selected;
        int previousProjectCount;
        int nextProjectCount;
        int loadProjectCount;
        int saveProjectCount;

        private final IMasterTrack masterTrack = (IMasterTrack) Proxy.newProxyInstance (
            IMasterTrack.class.getClassLoader (), new Class<?> [] { IMasterTrack.class },
            (proxy, method, args) -> {
                switch (method.getName ())
                {
                    case "doesExist", "isActivated": return true;
                    case "getName": return "Master";
                    case "getIndex", "getPosition": return 8;
                    case "getColor": return ColorEx.GRAY;
                    case "isSelected": return this.selected;
                    case "select": this.selected = true; return null;
                    case "getVolumeParameter": return this.volume.parameter;
                    case "getPanParameter": return this.pan.parameter;
                    case "getVolume", "getModulatedVolume": return this.volume.value;
                    case "getPan", "getModulatedPan": return this.pan.value;
                    case "getVolumeStr": return Integer.toString (this.volume.value);
                    case "getPanStr": return Integer.toString (this.pan.value);
                    case "getVu", "getVuLeft", "getVuRight": return 0;
                    case "resetVolume": this.volume.value = 64; return null;
                    case "resetPan": this.pan.value = 64; return null;
                    case "touchVolume": this.volume.touched = (boolean) args[0]; return null;
                    case "touchPan": this.pan.touched = (boolean) args[0]; return null;
                    case "setVolumeIndication": case "setPanIndication": return null;
                    case "isMute": return this.muted;
                    case "setMute": this.muted = (boolean) args[0]; return null;
                    case "toggleMute": this.muted = !this.muted; return null;
                    case "isSolo": return this.solo;
                    case "setSolo": this.solo = (boolean) args[0]; return null;
                    case "toggleSolo": this.solo = !this.solo; return null;
                    case "isRecArm": return this.recArmed;
                    case "setRecArm": this.recArmed = (boolean) args[0]; return null;
                    case "toggleRecArm": this.recArmed = !this.recArmed; return null;
                    default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                }
            });

        private final IProject project = (IProject) Proxy.newProxyInstance (
            IProject.class.getClassLoader (), new Class<?> [] { IProject.class },
            (proxy, method, args) -> {
                switch (method.getName ())
                {
                    case "getName": return "Virtual Project";
                    case "previous": this.previousProjectCount++; return null;
                    case "next": this.nextProjectCount++; return null;
                    case "load": this.loadProjectCount++; return null;
                    case "save": this.saveProjectCount++; return null;
                    case "getCueVolumeParameter": return this.cueVolume.parameter;
                    case "getCueMixParameter": return this.cueMix.parameter;
                    case "getCueVolume": return this.cueVolume.value;
                    case "getCueMix": return this.cueMix.value;
                    case "getCueVolumeStr": return Integer.toString (this.cueVolume.value);
                    case "getCueMixStr": return Integer.toString (this.cueMix.value);
                    case "resetCueVolume": this.cueVolume.value = 64; return null;
                    case "resetCueMix": this.cueMix.value = 64; return null;
                    case "touchCueVolume": this.cueVolume.touched = (boolean) args[0]; return null;
                    case "touchCueMix": this.cueMix.touched = (boolean) args[0]; return null;
                    default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                }
            });

        // The Bitwig Arranger service is retained for its ordinary timeline,
        // cue-marker and view controls; it is unrelated to Push note-edit mode.
        private final boolean [] arrangerFlags = new boolean [7];
        private final IArranger arranger = (IArranger) Proxy.newProxyInstance (
            IArranger.class.getClassLoader (), new Class<?> [] { IArranger.class },
            (proxy, method, args) -> switch (method.getName ())
            {
                case "areCueMarkersVisible" -> this.arrangerFlags[0];
                case "isPlaybackFollowEnabled" -> this.arrangerFlags[1];
                case "hasDoubleRowTrackHeight" -> this.arrangerFlags[2];
                case "isClipLauncherVisible" -> this.arrangerFlags[3];
                case "isTimelineVisible" -> this.arrangerFlags[4];
                case "isIoSectionVisible" -> this.arrangerFlags[5];
                case "areEffectTracksVisible" -> this.arrangerFlags[6];
                case "toggleCueMarkerVisibility" -> { this.arrangerFlags[0] = !this.arrangerFlags[0]; yield null; }
                case "togglePlaybackFollow" -> { this.arrangerFlags[1] = !this.arrangerFlags[1]; yield null; }
                case "toggleTrackRowHeight" -> { this.arrangerFlags[2] = !this.arrangerFlags[2]; yield null; }
                case "toggleClipLauncher" -> { this.arrangerFlags[3] = !this.arrangerFlags[3]; yield null; }
                case "toggleTimeLine" -> { this.arrangerFlags[4] = !this.arrangerFlags[4]; yield null; }
                case "toggleIoSection" -> { this.arrangerFlags[5] = !this.arrangerFlags[5]; yield null; }
                case "toggleEffectTracks" -> { this.arrangerFlags[6] = !this.arrangerFlags[6]; yield null; }
                default -> defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });

        private final IApplication application = (IApplication) Proxy.newProxyInstance (
            IApplication.class.getClassLoader (), new Class<?> [] { IApplication.class },
            (proxy, method, args) -> switch (method.getName ())
            {
                case "isEngineActive" -> this.engineActive;
                case "toggleEngineActive" -> { this.engineActive = !this.engineActive; yield null; }
                case "setEngineActive" -> { this.engineActive = (boolean) args[0]; yield null; }
                default -> defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });

        IMasterTrack masterTrack () { return this.masterTrack; }
        IProject project () { return this.project; }
        IApplication application () { return this.application; }
        IArranger arranger () { return this.arranger; }
    }

    private static final class GrooveModel
    {
        final MixerModel.ParameterState enabled = new MixerModel.ParameterState ("Groove Enabled");
        final MixerModel.ParameterState shuffleAmount = new MixerModel.ParameterState ("Shuffle Amount");
        final MixerModel.ParameterState shuffleRate = new MixerModel.ParameterState ("Shuffle Rate");
        final MixerModel.ParameterState accentAmount = new MixerModel.ParameterState ("Groove Accent");
        final MixerModel.ParameterState accentPhase = new MixerModel.ParameterState ("Accent Phase");
        final MixerModel.ParameterState accentRate = new MixerModel.ParameterState ("Accent Rate");
        GrooveModel () { this.enabled.value = 0; }
        private final IGroove groove = (IGroove) Proxy.newProxyInstance (
            IGroove.class.getClassLoader (), new Class<?> [] { IGroove.class },
            (proxy, method, args) -> switch (method.getName ())
            {
                case "getParameter" -> switch ((GrooveParameterID) args[0])
                {
                    case ENABLED -> this.enabled.parameter;
                    case SHUFFLE_AMOUNT -> this.shuffleAmount.parameter;
                    case SHUFFLE_RATE -> this.shuffleRate.parameter;
                    case ACCENT_AMOUNT -> this.accentAmount.parameter;
                    case ACCENT_PHASE -> this.accentPhase.parameter;
                    case ACCENT_RATE -> this.accentRate.parameter;
                };
                case "enableObservers", "setIndication" -> null;
                default -> defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
        IGroove groove () { return this.groove; }
    }

    private static final class NewClipModel
    {
        private final boolean [] available = new boolean [8];
        private final int [] selectedSlot = { 1 };
        private final boolean [] trackPlaying = { true };
        private final boolean [] trackExists = { false };
        private final boolean [] otherTrackPlaying = { true };
        private RecordQuantization recordQuantization = RecordQuantization.RES_OFF;
        private boolean recordQuantizationNoteLength;
        private int recordQuantizationSetCount;
        private int recordQuantizationNoteLengthToggleCount;
        private final int [] stopCount = { 0 };
        private final int [] createCount = { 0 };
        private final int [] lastSlotIndex = { -1 };
        private final int [] lastLength = { -1 };
        private final boolean [] lastOverdub = { false };
        private final ISlot [] slots = new ISlot [8];
        private final ISlotBank slotBank;
        private final ICursorTrack cursorTrack;

        NewClipModel ()
        {
            Arrays.fill (this.available, true);
            for (int i = 0; i < this.slots.length; i++)
            {
                final int index = i;
                this.slots[i] = (ISlot) Proxy.newProxyInstance (
                    ISlot.class.getClassLoader (), new Class<?> [] { ISlot.class },
                    (proxy, method, args) -> switch (method.getName ())
                    {
                        case "doesExist" -> true;
                        case "getIndex", "getPosition" -> index;
                        case "getName" -> "Clip slot " + index;
                        case "hasContent" -> !this.available[index];
                        case "isPlaying", "isRecording", "isPlayingQueued", "isRecordingQueued", "isStopQueued" -> false;
                        default -> defaultValue (method.getReturnType (), method.getGenericReturnType ());
                    });
            }
            this.slotBank = (ISlotBank) Proxy.newProxyInstance (
                ISlotBank.class.getClassLoader (), new Class<?> [] { ISlotBank.class },
                (proxy, method, args) -> {
                    switch (method.getName ())
                    {
                        case "getPageSize", "size": return this.slots.length;
                        case "getSelectedItem": return Optional.of (this.slots[this.selectedSlot[0]]);
                        case "getItem": return this.slots[(int) args[0]];
                        case "getEmptySlot":
                            final int start = Math.max (0, Math.min (this.slots.length - 1, (int) args[0]));
                            for (int offset = 0; offset < this.slots.length; offset++)
                            {
                                final int index = (start + offset) % this.slots.length;
                                if (this.available[index])
                                    return Optional.of (this.slots[index]);
                            }
                            return Optional.empty ();
                        default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                    }
                });
            this.cursorTrack = (ICursorTrack) Proxy.newProxyInstance (
                ICursorTrack.class.getClassLoader (), new Class<?> [] { ICursorTrack.class },
                (proxy, method, args) -> {
                    switch (method.getName ())
                    {
                        case "doesExist": return this.trackExists[0];
                        case "getPosition": return trackIndex;
                        case "getSlotBank": return this.slotBank;
                        case "getColor": return ColorEx.BLUE;
                        case "isPlaying": return this.trackPlaying[0];
                        case "getRecordQuantizationGrid": return this.recordQuantization;
                        case "setRecordQuantizationGrid":
                            this.recordQuantization = (RecordQuantization) args[0];
                            this.recordQuantizationSetCount++;
                            return null;
                        case "isRecordQuantizationNoteLength": return this.recordQuantizationNoteLength;
                        case "toggleRecordQuantizationNoteLength":
                            this.recordQuantizationNoteLength = !this.recordQuantizationNoteLength;
                            this.recordQuantizationNoteLengthToggleCount++;
                            return null;
                        case "stop": this.trackPlaying[0] = false; this.stopCount[0]++; return null;
                        default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                    }
                });
        }

        ICursorTrack cursorTrack () { return this.cursorTrack; }
        RecordQuantization recordQuantization () { return this.recordQuantization; }
        boolean isRecordQuantizationNoteLength () { return this.recordQuantizationNoteLength; }
        int recordQuantizationSetCount () { return this.recordQuantizationSetCount; }
        int recordQuantizationNoteLengthToggleCount () { return this.recordQuantizationNoteLengthToggleCount; }
        void setSlotAvailable (final int index, final boolean value) { this.available[index] = value; }
        void setSelectedSlot (final int index) { this.selectedSlot[0] = Math.max (0, Math.min (this.slots.length - 1, index)); }
        void setTrackPlaying (final boolean value) { this.trackPlaying[0] = value; }
        void setTrackExists (final boolean value) { this.trackExists[0] = value; }
        boolean isTrackPlaying () { return this.trackPlaying[0]; }
        boolean isOtherTrackPlaying () { return this.otherTrackPlaying[0]; }
        int stopCount () { return this.stopCount[0]; }
        int createCount () { return this.createCount[0]; }
        int lastSlotIndex () { return this.lastSlotIndex[0]; }
        int lastLength () { return this.lastLength[0]; }
        boolean lastOverdub () { return this.lastOverdub[0]; }

        void createNoteClip (final Object [] args)
        {
            this.createCount[0]++;
            this.lastSlotIndex[0] = ((ISlot) args[1]).getIndex ();
            this.lastLength[0] = (int) args[2];
            this.lastOverdub[0] = (boolean) args[3];
            this.available[this.lastSlotIndex[0]] = false;
        }

        void resetScenario ()
        {
            Arrays.fill (this.available, true);
            this.selectedSlot[0] = 1;
            this.trackExists[0] = true;
            this.trackPlaying[0] = false;
            this.otherTrackPlaying[0] = true;
            this.stopCount[0] = 0;
            this.createCount[0] = 0;
            this.lastSlotIndex[0] = -1;
            this.lastLength[0] = -1;
            this.lastOverdub[0] = false;
        }
    }

    /**
     * Deterministic but stateful browser implementation for the API-17 runtime
     * bench. It intentionally models selection, page bounds, filters and
     * result lists rather than returning generic empty proxy defaults.
     */
    private static final class BrowserModel
    {
        private static final String [] CONTENT_TYPES = { "Devices", "Presets", "Samples" };
        private final int [] filterCursors = { 2, 1, 3, 4, 5, 6, 7, 8 };
        private final int [] filterItemCount = { 16, 16, 16, 16, 16, 16, 16, 16 };
        private final int [] nullFilterItemIndex = { -1, -1, -1, -1, -1, -1, -1, -1 };
        private final int [] missingFilterItemIndex = { -1, -1, -1, -1, -1, -1, -1, -1 };
        private final int [] resultItemCount = { 16 };
        private final IBrowserColumn [] columns = new IBrowserColumn [8];
        private final int [] resultCursor = { 2 };
        private final int [] contentType = { 1 };
        private final boolean [] active = { false };
        private final boolean [] preview = { true };
        private final String [] infoText = { "Insert device: Choose a category" };
        private final int [] selectedColumn = { 0 };
        private boolean filterColumnSelectionFrozen;
        private final IBrowser browser;

        BrowserModel ()
        {
            for (int i = 0; i < this.columns.length; i++)
            {
                final int column = i;
                this.columns[i] = (IBrowserColumn) Proxy.newProxyInstance (
                    IBrowserColumn.class.getClassLoader (), new Class<?> [] { IBrowserColumn.class },
                    (proxy, method, args) -> {
                        switch (method.getName ())
                        {
                            case "doesExist": case "doesCursorExist": return true;
                            case "getIndex": case "getPosition": return column;
                            case "getName": return "Filter " + column;
                            case "getWildcard": return "All";
                            case "getCursorName": return "Category " + this.filterCursors[column];
                            case "getItems":
                                final IBrowserColumnItem [] items = new IBrowserColumnItem [this.filterItemCount[column]];
                                for (int item = 0; item < items.length; item++)
                                    items[item] = item == this.nullFilterItemIndex[column] ? null : this.filterItem (column, item);
                                return items;
                            case "getCursorIndex": return this.filterCursors[column];
                            case "setCursorIndex":
                                this.filterCursors[column] = this.clampFilterCursor (column, (int) args[0]);
                                return null;
                            case "selectPreviousItem":
                                this.filterCursors[column] = this.clampFilterCursor (column, this.filterCursors[column] - 1);
                                return null;
                            case "selectNextItem":
                                this.filterCursors[column] = this.clampFilterCursor (column, this.filterCursors[column] + 1);
                                return null;
                            case "scrollItemPageUp":
                                this.filterCursors[column] = Math.max (0, this.filterCursors[column] - 8);
                                return null;
                            case "scrollItemPageDown":
                                this.filterCursors[column] = this.clampFilterCursor (column, this.filterCursors[column] + 8);
                                return null;
                            case "resetFilter": this.filterCursors[column] = 0; return null;
                            default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                        }
                    });
            }
            this.browser = (IBrowser) Proxy.newProxyInstance (IBrowser.class.getClassLoader (),
                new Class<?> [] { IBrowser.class }, (proxy, method, args) -> {
                    switch (method.getName ())
                    {
                        case "isActive": return this.active[0];
                        case "addActiveObserver":
                            ((IValueObserver<Boolean>) args[0]).update (Boolean.valueOf (this.active[0]));
                            return null;
                        case "getSelectedContentTypeIndex": return this.contentType[0];
                        case "getSelectedContentType": return CONTENT_TYPES[this.contentType[0]];
                        case "getContentTypeNames": return CONTENT_TYPES.clone ();
                        case "hasPreviousContentType": return this.contentType[0] > 0;
                        case "hasNextContentType": return this.contentType[0] < CONTENT_TYPES.length - 1;
                        case "previousContentType": this.contentType[0] = Math.max (0, this.contentType[0] - 1); return null;
                        case "nextContentType": this.contentType[0] = Math.min (CONTENT_TYPES.length - 1, this.contentType[0] + 1); return null;
                        case "isPresetContentType": return this.contentType[0] == 1;
                        case "isPreviewEnabled": return this.preview[0];
                        case "togglePreviewEnabled": this.preview[0] = !this.preview[0]; return null;
                        case "setPreviewEnabled": this.preview[0] = (boolean) args[0]; return null;
                        case "stopBrowsing": this.active[0] = false; return null;
                        case "replace": case "addDevice": case "insertBeforeCursorDevice": case "insertAfterCursorDevice":
                            this.active[0] = true; return null;
                        case "getFilterColumnCount": return this.columns.length;
                        case "getFilterColumnNames": return new String [] { "Category", "Vendor", "Type", "Maker", "Format", "Character", "Location", "Preset" };
                        case "getFilterColumn": return this.columns[(int) args[0]];
                        case "getSelectedFilterColumn": return this.columns[this.selectedColumn[0]];
                        case "selectPreviousFilterColumn":
                            if (!this.filterColumnSelectionFrozen)
                                this.selectedColumn[0] = Math.max (0, this.selectedColumn[0] - 1);
                            return null;
                        case "selectNextFilterColumn":
                            if (!this.filterColumnSelectionFrozen)
                                this.selectedColumn[0] = Math.min (this.columns.length - 1, this.selectedColumn[0] + 1);
                            return null;
                        case "selectPreviousFilterItem":
                            this.filterCursors[(int) args[0]] = this.clampFilterCursor ((int) args[0], this.filterCursors[(int) args[0]] - 1); return null;
                        case "selectNextFilterItem":
                            this.filterCursors[(int) args[0]] = this.clampFilterCursor ((int) args[0], this.filterCursors[(int) args[0]] + 1); return null;
                        case "previousFilterItemPage":
                            this.filterCursors[(int) args[0]] = Math.max (0, this.filterCursors[(int) args[0]] - 8); return null;
                        case "nextFilterItemPage":
                            this.filterCursors[(int) args[0]] = this.clampFilterCursor ((int) args[0], this.filterCursors[(int) args[0]] + 8); return null;
                        case "getSelectedFilterItemIndex": return this.filterCursors[(int) args[0]];
                        case "resetFilterColumn": this.filterCursors[(int) args[0]] = 0; return null;
                        case "getResultColumnItems":
                            final IBrowserColumnItem [] results = new IBrowserColumnItem [this.resultItemCount[0]];
                            for (int item = 0; item < results.length; item++)
                                results[item] = this.resultItem (item);
                            return results;
                        case "selectPreviousResult": this.resultCursor[0] = this.clampResultCursor (this.resultCursor[0] - 1); return null;
                        case "selectNextResult": this.resultCursor[0] = this.clampResultCursor (this.resultCursor[0] + 1); return null;
                        case "getSelectedResult": return this.resultItemCount[0] == 0 ? "" : "Preset " + this.resultCursor[0];
                        case "getNumResults": return this.resultItemCount[0];
                        case "getNumFilterColumnEntries": return 16;
                        case "getInfoText": return this.infoText[0];
                        default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                    }
                });
        }

        IBrowser browser () { return this.browser; }
        void setActive (final boolean value) { this.active[0] = value; }
        boolean isActive () { return this.active[0]; }
        int filterCursor (final int column) { return this.filterCursors[column]; }
        int resultCursor () { return this.resultCursor[0]; }
        int contentTypeIndex () { return this.contentType[0]; }
        int selectedColumnIndex () { return this.selectedColumn[0]; }
        void setSelectedColumnIndex (final int value) { this.selectedColumn[0] = Math.max (0, Math.min (this.columns.length - 1, value)); }
        void setFilterColumnSelectionFrozen (final boolean value) { this.filterColumnSelectionFrozen = value; }
        void setFilterCursor (final int column, final int value) { this.filterCursors[column] = this.clampFilterCursor (column, value); }
        void setResultCursor (final int value) { this.resultCursor[0] = this.clampResultCursor (value); }
        void setFilterItemCount (final int value) { for (int column = 0; column < this.filterItemCount.length; column++) this.setFilterItemCount (column, value); }
        void setFilterItemCount (final int column, final int value)
        {
            this.filterItemCount[column] = Math.max (0, value);
            this.filterCursors[column] = this.clampFilterCursor (column, this.filterCursors[column]);
        }

        void setFilterItemNull (final int column, final int item) { this.nullFilterItemIndex[column] = item; }
        void setFilterItemMissing (final int column, final int item) { this.missingFilterItemIndex[column] = item; }
        void clearFilterItemOverrides (final int column)
        {
            this.nullFilterItemIndex[column] = -1;
            this.missingFilterItemIndex[column] = -1;
        }


        private int clampFilterCursor (final int column, final int value)
        {
            return Math.max (0, Math.min (Math.max (0, this.filterItemCount[column] - 1), value));
        }
        void setResultItemCount (final int value)
        {
            this.resultItemCount[0] = Math.max (0, value);
            this.resultCursor[0] = this.clampResultCursor (this.resultCursor[0]);
        }

        private int clampResultCursor (final int value)
        {
            return Math.max (0, Math.min (Math.max (0, this.resultItemCount[0] - 1), value));
        }
        void setInfoText (final String value) { this.infoText[0] = value; }

        private IBrowserColumnItem filterItem (final int column, final int item)
        {
            return this.item (item, "Category " + item, () -> this.filterCursors[column] == item,
                item != this.missingFilterItemIndex[column]);
        }

        private IBrowserColumnItem resultItem (final int item)
        {
            return this.item (item, "Preset " + item, () -> this.resultCursor[0] == item);
        }

        private IBrowserColumnItem item (final int index, final String name, final Supplier<Boolean> selected)
        {
            return this.item (index, name, selected, true);
        }


        private IBrowserColumnItem item (final int index, final String name, final Supplier<Boolean> selected, final boolean exists)
        {
            return (IBrowserColumnItem) Proxy.newProxyInstance (
                IBrowserColumnItem.class.getClassLoader (), new Class<?> [] { IBrowserColumnItem.class },
                (proxy, method, args) -> {
                    switch (method.getName ())
                    {
                        case "doesExist": return exists;
                        case "getIndex": case "getPosition": return index;
                        case "getName": return args != null && args.length > 0
                            ? name.substring (0, Math.min (name.length (), (int) args[0])) : name;
                        case "isSelected": return selected.get ();
                        case "getHitCount": return 12 + index;
                        case "setSelected": case "select": return null;
                        default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                    }
                });
        }
    }

    private static ICursorDevice cursorDeviceProxy (final IParameterBank parameters, final State state)
    {
        final IDeviceBank devices = (IDeviceBank) Proxy.newProxyInstance (
            IDeviceBank.class.getClassLoader (), new Class<?> [] { IDeviceBank.class },
            (proxy, method, args) -> {
                if (method.getName ().equals ("getPageSize"))
                    return 8;
                if (method.getName ().equals ("canScrollBackwards"))
                    return Boolean.valueOf (deviceIndex > 0);
                if (method.getName ().equals ("canScrollForwards"))
                    return Boolean.valueOf (deviceIndex < 15);
                if (method.getName ().equals ("canScrollPageBackwards"))
                    return Boolean.valueOf (deviceIndex > 0);
                if (method.getName ().equals ("canScrollPageForwards"))
                    return Boolean.valueOf (deviceIndex < 15);
                if (method.getName ().equals ("getItem"))
                {
                    final int targetIndex = (int) args[0];
                    return Proxy.newProxyInstance (de.mossgrabers.framework.daw.data.IDevice.class.getClassLoader (),
                        new Class<?> [] { de.mossgrabers.framework.daw.data.IDevice.class },
                        (p, m, a) -> switch (m.getName ())
                        {
                            case "doesExist" -> Boolean.valueOf (deviceSlotExists);
                            case "getName" -> virtualDeviceBankNames[targetIndex % virtualDeviceBankNames.length];
                            case "getPosition" -> Integer.valueOf (targetIndex);
                            case "select" -> {
                                MODEL_ACTIONS.add ("device.select");
                                MODEL_ACTIONS.add ("device.select:" + targetIndex);
                                yield null;
                            }
                            default -> defaultValue (m.getReturnType (), m.getGenericReturnType ());
                        });
                }
                if (List.of ("selectPreviousItem", "selectNextItem", "selectPreviousPage", "selectNextPage").contains (method.getName ()))
                {
                    MODEL_ACTIONS.add ("device." + method.getName ());
                    switch (method.getName ())
                    {
                        case "selectPreviousItem": deviceIndex = Math.max (0, deviceIndex - 1); break;
                        case "selectNextItem": deviceIndex = Math.min (15, deviceIndex + 1); break;
                        case "selectPreviousPage": deviceIndex = Math.max (0, deviceIndex - 8); break;
                        case "selectNextPage": deviceIndex = Math.min (15, deviceIndex + 8); break;
                        default: break;
                    }
                    return null;
                }
                return defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
        final IParameterPageBank pages = (IParameterPageBank) Proxy.newProxyInstance (
            IParameterPageBank.class.getClassLoader (), new Class<?> [] { IParameterPageBank.class },
            (proxy, method, args) -> {
                if (method.getName ().equals ("getPageSize"))
                    return 8;
                if (method.getName ().equals ("canScrollPageBackwards"))
                    return Boolean.valueOf (parameterPageIndex > 0);
                if (method.getName ().equals ("canScrollPageForwards"))
                    return Boolean.valueOf (parameterPageIndex < 3);
                if (method.getName ().equals ("getItem"))
                    return virtualParameterPages[(int) args[0]];
                if (method.getName ().equals ("selectPage"))
                {
                    MODEL_ACTIONS.add ("parameterPage.selectPage:" + args[0]);
                    parameterPageIndex = (int) args[0];
                    return null;
                }
                if (List.of ("selectPreviousPage", "selectNextPage").contains (method.getName ()))
                {
                    MODEL_ACTIONS.add ("parameterPage." + method.getName ());
                    parameterPageIndex = method.getName ().equals ("selectPreviousPage")
                        ? Math.max (0, parameterPageIndex - 1) : Math.min (3, parameterPageIndex + 1);
                    return null;
                }
                return defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
        return (ICursorDevice) Proxy.newProxyInstance (ICursorDevice.class.getClassLoader (),
            new Class<?> [] { ICursorDevice.class }, (proxy, method, args) -> {
                switch (method.getName ())
                {
                    case "doesExist": return Boolean.valueOf (cursorDeviceExists);
                    case "getIndex": return Integer.valueOf (deviceIndex);
                    case "getPosition": return Integer.valueOf (virtualCursorDevicePosition);
                    case "getName": return virtualCursorDeviceName;
                    case "isNested": return Boolean.valueOf (virtualCursorDeviceNested);
                    case "hasLayers": return Boolean.valueOf (virtualCursorDeviceHasLayers);
                    case "selectParent":
                        MODEL_ACTIONS.add ("cursorDevice.selectParent");
                        if (!virtualSuppressParentCursorUpdate)
                            state.scheduled.add (new ScheduledTask (73, () -> {
                                virtualCursorDeviceName = virtualParentNestedAfterSelect ? "Nested Parent" : "Outer Parent";
                                virtualCursorDevicePosition = Math.max (0, virtualCursorDevicePosition - 1);
                                virtualCursorDeviceNested = virtualParentNestedAfterSelect;
                                virtualCursorDeviceHasLayers = virtualParentHasLayersAfterSelect;
                                virtualDeviceBankNames = virtualParentNestedAfterSelect
                                    ? new String [] { "Nested sibling 0", "Nested sibling 1", "Nested sibling 2", "Nested sibling 3", "Nested sibling 4", "Nested sibling 5", "Nested sibling 6", "Nested sibling 7" }
                                    : new String [] { "Outer sibling 0", "Outer sibling 1", "Outer sibling 2", "Outer sibling 3", "Outer sibling 4", "Outer sibling 5", "Outer sibling 6", "Outer sibling 7" };
                            }));
                        return null;
                    case "selectChannel":
                        MODEL_ACTIONS.add ("cursorDevice.selectChannel");
                        return null;
                    case "swapWithPrevious":
                        MODEL_ACTIONS.add ("cursorDevice.swapWithPrevious");
                        return null;
                    case "swapWithNext":
                        MODEL_ACTIONS.add ("cursorDevice.swapWithNext");
                        return null;
                    case "getParameterBank": return parameters;
                    case "getDeviceBank": return devices;
                    case "getParameterPageBank": return pages;
                    case "getSlotChains":
                        if (!SUPPORTED_CAPABILITIES.contains (Capability.HAS_SLOT_CHAINS))
                            throw new AssertionError ("Unsupported slot-chain capability was queried");
                        return virtualSlotChains.clone ();
                    case "selectSlotChain":
                        if (!SUPPORTED_CAPABILITIES.contains (Capability.HAS_SLOT_CHAINS))
                            throw new AssertionError ("Unsupported slot-chain capability was invoked");
                        MODEL_ACTIONS.add ("device.selectSlotChain:" + args[0]);
                        deviceIndex = 0;
                        if (!virtualSuppressChainCursorUpdate)
                            state.scheduled.add (new ScheduledTask (73, () -> {
                                // Simulate a chain child whose name, position and
                                // nesting flags match the previous cursor. The
                                // sibling-bank contents still identify the change.
                                virtualDeviceBankNames = new String [] {
                                    "Slot " + args[0] + " child 0", "Slot " + args[0] + " child 1",
                                    "Slot " + args[0] + " child 2", "Slot " + args[0] + " child 3",
                                    "Slot " + args[0] + " child 4", "Slot " + args[0] + " child 5",
                                    "Slot " + args[0] + " child 6", "Slot " + args[0] + " child 7"
                                };
                            }));
                        return null;
                    case "isEnabled": return Boolean.valueOf (virtualCursorDeviceEnabled);
                    case "toggleEnabledState":
                        virtualCursorDeviceEnabled = !virtualCursorDeviceEnabled;
                        MODEL_ACTIONS.add ("cursorDevice.toggleEnabledState");
                        return null;
                    case "isExpanded": return Boolean.valueOf (virtualCursorDeviceExpanded);
                    case "toggleExpanded":
                        virtualCursorDeviceExpanded = !virtualCursorDeviceExpanded;
                        MODEL_ACTIONS.add ("cursorDevice.toggleExpanded");
                        return null;
                    case "isWindowOpen": return Boolean.valueOf (virtualCursorDeviceWindowOpen);
                    case "toggleWindowOpen":
                        virtualCursorDeviceWindowOpen = !virtualCursorDeviceWindowOpen;
                        MODEL_ACTIONS.add ("cursorDevice.toggleWindowOpen");
                        return null;
                    case "toggleParameterPageSectionVisible":
                        if (!SUPPORTED_CAPABILITIES.contains (Capability.HAS_PARAMETER_PAGE_SECTION))
                            throw new AssertionError ("Unsupported parameter-page-section capability was invoked");
                        virtualCursorDeviceParametersVisible = !virtualCursorDeviceParametersVisible;
                        MODEL_ACTIONS.add ("cursorDevice.toggleParameterPageSectionVisible");
                        return null;
                    case "isParameterPageSectionVisible":
                        if (!SUPPORTED_CAPABILITIES.contains (Capability.HAS_PARAMETER_PAGE_SECTION))
                            throw new AssertionError ("Unsupported parameter-page-section state was read");
                        return Boolean.valueOf (virtualCursorDeviceParametersVisible);
                    case "togglePinned":
                        if (!SUPPORTED_CAPABILITIES.contains (Capability.HAS_PINNING))
                            throw new AssertionError ("Unsupported pinning capability was invoked");
                        virtualCursorDevicePinned = !virtualCursorDevicePinned;
                        MODEL_ACTIONS.add ("cursorDevice.togglePinned");
                        return null;
                    case "isPinned":
                        if (!SUPPORTED_CAPABILITIES.contains (Capability.HAS_PINNING))
                            throw new AssertionError ("Unsupported pinning state was read");
                        return Boolean.valueOf (virtualCursorDevicePinned);
                    default:
                        return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                }
            });
    }

    private static IParameterBank parameterBankProxy ()
    {
        return (IParameterBank) Proxy.newProxyInstance (IParameterBank.class.getClassLoader (),
            new Class<?> [] { IParameterBank.class }, (proxy, method, args) -> {
                if (List.of ("scrollBackwards", "scrollForwards", "selectPreviousPage", "selectNextPage").contains (method.getName ()))
                {
                    MODEL_ACTIONS.add ("parameterBank." + method.getName ());
                    switch (method.getName ())
                    {
                        case "scrollBackwards": parameterPageIndex = Math.max (0, parameterPageIndex - 1); break;
                        case "scrollForwards": parameterPageIndex = Math.min (3, parameterPageIndex + 1); break;
                        case "selectPreviousPage": parameterPageIndex = Math.max (0, parameterPageIndex - 1); break;
                        case "selectNextPage": parameterPageIndex = Math.min (3, parameterPageIndex + 1); break;
                        default: break;
                    }
                    return null;
                }
                if (method.getName ().equals ("getPageSize"))
                    return 8;
                if (method.getName ().equals ("getItem"))
                {
                    final int parameterIndex = (int) args[0];
                    return Proxy.newProxyInstance (IParameter.class.getClassLoader (),
                        new Class<?> [] { IParameter.class },
                        (p, m, a) -> switch (m.getName ())
                        {
                            case "doesExist" -> Boolean.valueOf (virtualDeviceParametersExist);
                            case "touchValue" -> {
                                MODEL_ACTIONS.add ("parameter.touch:" + parameterIndex + ":" + a[0]);
                                yield null;
                            }
                            case "changeValue" -> {
                                MODEL_ACTIONS.add ("parameter.changeValue:" + parameterIndex + ":" + a[0]);
                                yield null;
                            }
                            default -> defaultValue (m.getReturnType (), m.getGenericReturnType ());
                        });
                }
                return defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
    }

    private static ISceneBank sceneBankProxy ()
    {
        return (ISceneBank) Proxy.newProxyInstance (ISceneBank.class.getClassLoader (),
            new Class<?> [] { ISceneBank.class }, (proxy, method, args) -> {
                if (List.of ("scrollBackwards", "scrollForwards", "selectPreviousPage", "selectNextPage").contains (method.getName ()))
                {
                    MODEL_ACTIONS.add ("scene." + method.getName ());
                    switch (method.getName ())
                    {
                        case "scrollBackwards": sceneIndex = Math.max (0, sceneIndex - 1); break;
                        case "scrollForwards": sceneIndex = Math.min (15, sceneIndex + 1); break;
                        case "selectPreviousPage": sceneIndex = Math.max (0, sceneIndex - 8); break;
                        case "selectNextPage": sceneIndex = Math.min (15, sceneIndex + 8); break;
                        default: break;
                    }
                    return null;
                }
                if (method.getName ().equals ("getPageSize"))
                    return 8;
                if (method.getName ().equals ("getSelectedItem"))
                    return Optional.empty ();
                if (method.getName ().equals ("getItem"))
                    return Proxy.newProxyInstance (IScene.class.getClassLoader (),
                        new Class<?> [] { IScene.class },
                        (p, m, a) -> defaultValue (m.getReturnType (), m.getGenericReturnType ()));
                return defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
    }

    private static ITrackBank trackBankProxy (final MixerModel mixer)
    {
        return (ITrackBank) Proxy.newProxyInstance (ITrackBank.class.getClassLoader (),
            new Class<?> [] { ITrackBank.class }, (proxy, method, args) -> {
                if (List.of ("selectPreviousItem", "selectNextItem", "selectPreviousPage", "selectNextPage").contains (method.getName ()))
                {
                    MODEL_ACTIONS.add ("track." + method.getName ());
                    switch (method.getName ())
                    {
                        case "selectPreviousItem": trackIndex = Math.max (0, trackIndex - 1); break;
                        case "selectNextItem": trackIndex = Math.min (15, trackIndex + 1); break;
                        case "selectPreviousPage": trackIndex = Math.max (0, trackIndex - 8); break;
                        case "selectNextPage": trackIndex = Math.min (15, trackIndex + 8); break;
                        default: break;
                    }
                    return null;
                }
                if (method.getName ().equals ("getPageSize"))
                    return 8;
                if (method.getName ().equals ("getSelectedChannelColorEntry"))
                    return "DAW_COLOR_RED";
                if (method.getName ().equals ("stop"))
                { mixer.stopAll (); return null; }
                if (method.getName ().equals ("addSelectionObserver"))
                {
                    mixer.addTrackSelectionObserver ((de.mossgrabers.framework.observer.IItemSelectionObserver) args[0]);
                    return null;
                }
                if (method.getName ().equals ("addNoteObserver"))
                {
                    TRACK_NOTE_OBSERVERS.add ((INoteObserver) args[0]);
                    return null;
                }
                if (method.getName ().equals ("getSelectedItem"))
                    return navigationContext ? Optional.of (mixer.track (Math.floorMod (trackIndex, 8))) : Optional.empty ();
                if (method.getName ().equals ("getSceneBank"))
                    return sceneBankProxy (); // ITrackBank exposes the 8-slot clip-launcher page, not the global 64-scene bank.
                if (method.getName ().equals ("getItem"))
                    return mixer.track (Math.max (0, Math.min (7, (int) args[0])));
                if (method.getName ().equals ("canEditSend"))
                    return (int) args[0] >= 0 && (int) args[0] < 4;
                if (method.getName ().equals ("getEditSendName"))
                    return "Send " + ((int) args[0] + 1);
                return defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
    }

    /** Stateful track/channel/parameter bank used by real Push mixer modes. */
    private static final class MixerModel
    {
        private static final class ParameterState
        {
            int value = 64;
            int changes;
            int lastControl = -1;
            boolean touched;
            final IParameter parameter;

            ParameterState (final String name)
            {
                this.parameter = (IParameter) Proxy.newProxyInstance (
                    IParameter.class.getClassLoader (), new Class<?> [] { IParameter.class },
                    (proxy, method, args) -> this.invoke (name, method.getName (), args,
                        method.getReturnType (), method.getGenericReturnType ()));
            }

            Object invoke (final String name, final String method, final Object [] args,
                final Class<?> returnType, final Type genericType)
            {
                switch (method)
                {
                    case "doesExist": return true;
                    case "getName": return args != null && args.length > 0
                        ? name.substring (0, Math.min (name.length (), (int) args[0])) : name;
                    case "getValue": case "getModulatedValue": return this.value;
                    case "getDisplayedValue": return Integer.toString (this.value);
                    case "getIndex": case "getPosition": return 0;
                    case "getColor": return ColorEx.BLUE;
                    case "touchValue": this.touched = (boolean) args[0]; return null;
                    case "changeValue":
                    {
                        final int encoded = ((Number) args[args.length - 1]).intValue ();
                        final int delta = encoded > 64 ? encoded - 128 : encoded;
                        this.lastControl = encoded;
                        this.changes++;
                        this.value = Math.max (0, Math.min (127, this.value + delta));
                        return null;
                    }
                    case "setValue": case "setValueImmediatly":
                        this.value = Math.max (0, Math.min (127, ((Number) args[args.length - 1]).intValue ())); return null;
                    case "setNormalizedValue":
                        this.value = Math.max (0, Math.min (127, (int) Math.round (((Number) args[0]).doubleValue () * 127))); return null;
                    case "inc":
                        this.value = Math.max (0, Math.min (127, this.value + (int) Math.round (((Number) args[0]).doubleValue () * 127))); return null;
                    case "resetValue": this.value = 64; return null;
                    case "isSelected": return false;
                    default: return defaultValue (returnType, genericType);
                }
            }
        }

        private final ParameterState [] volumes = new ParameterState [8];
        private final ParameterState [] pans = new ParameterState [8];
        private final ParameterState [][] sends = new ParameterState [8][4];
        private static final class SlotState
        {
            boolean hasContent;
            boolean playing;
            boolean recording;
            boolean playingQueued;
            boolean recordingQueued;
            boolean stopQueued;
            boolean launchedImmediately;
            boolean selected;
            int launches;
            int immediateLaunches;
            int recordings;
            int pastes;
            int removals;
        }

        private final boolean [] muted = new boolean [8];
        private final boolean [] solo = new boolean [8];
        private final boolean [] trackPlaying = new boolean [8];
        private final boolean [] recArmed = new boolean [8];
        private final ITrack [] tracks = new ITrack [8];
        private final SlotState [][] slotStates = new SlotState [8][8];
        private final ISlotBank [] slotBanks = new ISlotBank [8];
        private final IScene [] scenes = new IScene [64];
        private final int [] sceneLaunches = new int [64];
        private final boolean [] sceneExists = new boolean [64];
        private final ISceneBank sceneBank;
        private final List<de.mossgrabers.framework.observer.IItemSelectionObserver> trackSelectionObservers = new java.util.ArrayList<> ();
        private int selectedTrack;
        private int selectedScene = -1;

        void addTrackSelectionObserver (final de.mossgrabers.framework.observer.IItemSelectionObserver observer)
        {
            this.trackSelectionObservers.add (observer);
        }

        void selectTrack (final int nextTrack)
        {
            final int boundedTrack = Math.max (0, Math.min (7, nextTrack));
            if (boundedTrack == this.selectedTrack)
                return;
            for (final var observer: List.copyOf (this.trackSelectionObservers))
                observer.call (this.selectedTrack, false);
            this.selectedTrack = boundedTrack;
            trackIndex = boundedTrack;
            for (final var observer: List.copyOf (this.trackSelectionObservers))
                observer.call (this.selectedTrack, true);
        }

        // Deliver the selected=true notification before the selected-item
        // cache changes, as can happen when host observers and model state
        // updates are not observed in the same callback turn.
        void selectTrackWithStaleSelection (final int nextTrack)
        {
            final int boundedTrack = Math.max (0, Math.min (7, nextTrack));
            if (boundedTrack == this.selectedTrack)
                return;
            for (final var observer: List.copyOf (this.trackSelectionObservers))
                observer.call (this.selectedTrack, false);
            for (final var observer: List.copyOf (this.trackSelectionObservers))
                observer.call (boundedTrack, true);
            this.selectedTrack = boundedTrack;
            trackIndex = boundedTrack;
        }

        MixerModel ()
        {
            for (int scene = 0; scene < this.scenes.length; scene++)
            {
                final int sceneIndex = scene;
                this.scenes[scene] = (IScene) Proxy.newProxyInstance (
                    IScene.class.getClassLoader (), new Class<?> [] { IScene.class },
                    (p, m, a) -> switch (m.getName ())
                    {
                        case "doesExist" -> true;
                        case "getIndex", "getPosition" -> sceneIndex;
                        case "getName" -> a == null || a.length == 0 ? "Scene " + (sceneIndex + 1)
                            : ("Scene " + (sceneIndex + 1)).substring (0, Math.min (("Scene " + (sceneIndex + 1)).length (), (int) a[0]));
                        case "getColor" -> ColorEx.BLUE;
                        case "isSelected" -> this.selectedScene == sceneIndex;
                        case "select" -> { this.selectedScene = sceneIndex; yield null; }
                        case "launch" -> { this.selectedScene = sceneIndex; this.sceneLaunches[sceneIndex]++; yield null; }
                        case "remove" -> { this.sceneExists[sceneIndex] = false; yield null; }
                        default -> defaultValue (m.getReturnType (), m.getGenericReturnType ());
                    });
            }
            this.sceneBank = (ISceneBank) Proxy.newProxyInstance (
                ISceneBank.class.getClassLoader (), new Class<?> [] { ISceneBank.class },
                (p, m, a) -> switch (m.getName ())
                {
                    case "getPageSize", "getItemCount", "size" -> 64;
                    case "getItem" -> this.scenes[Math.max (0, Math.min (63, (int) a[0]))];
                    case "getSelectedItem" -> this.selectedScene < 0 ? Optional.empty () : Optional.of (this.scenes[this.selectedScene]);
                    case "scrollBackwards" -> { MODEL_ACTIONS.add ("scene.scrollBackwards"); sceneIndex = Math.max (0, sceneIndex - 1); yield null; }
                    case "scrollForwards" -> { MODEL_ACTIONS.add ("scene.scrollForwards"); sceneIndex = Math.min (15, sceneIndex + 1); yield null; }
                    case "selectPreviousPage" -> { MODEL_ACTIONS.add ("scene.selectPreviousPage"); sceneIndex = Math.max (0, sceneIndex - 8); yield null; }
                    case "selectNextPage" -> { MODEL_ACTIONS.add ("scene.selectNextPage"); sceneIndex = Math.min (15, sceneIndex + 8); yield null; }
                    case "canScrollBackwards" -> sceneIndex > 0;
                    case "canScrollForwards" -> sceneIndex < 15;
                    case "canScrollPageBackwards" -> sceneIndex >= 8;
                    case "canScrollPageForwards" -> sceneIndex <= 7;
                    case "stop" -> { this.trackPlayingStopAll (); yield null; }
                    default -> defaultValue (m.getReturnType (), m.getGenericReturnType ());
                });
            for (int i = 0; i < this.tracks.length; i++)
            {
                final int index = i;
                this.volumes[i] = new ParameterState ("Track " + (i + 1) + " Volume");
                this.pans[i] = new ParameterState ("Track " + (i + 1) + " Pan");
                for (int send = 0; send < 4; send++)
                    this.sends[i][send] = new ParameterState ("Send " + (send + 1));
                final ISend [] sendItems = new ISend [4];
                for (int send = 0; send < sendItems.length; send++)
                {
                    final int sendIndex = send;
                    sendItems[send] = (ISend) Proxy.newProxyInstance (ISend.class.getClassLoader (),
                        new Class<?> [] { ISend.class }, (p, m, a) -> {
                            if (m.getName ().equals ("getColor")) return ColorEx.BLUE;
                            return this.sends[index][sendIndex].invoke ("Send " + (sendIndex + 1),
                                m.getName (), a, m.getReturnType (), m.getGenericReturnType ());
                        });
                }
                final ISlot [] slotItems = new ISlot [8];
                for (int slot = 0; slot < slotItems.length; slot++)
                {
                    final int slotIndex = slot;
                    final SlotState slotState = new SlotState ();
                    this.slotStates[index][slot] = slotState;
                    slotItems[slot] = (ISlot) Proxy.newProxyInstance (
                        ISlot.class.getClassLoader (), new Class<?> [] { ISlot.class },
                        (p, m, a) -> switch (m.getName ())
                        {
                            case "doesExist" -> true;
                            case "getIndex", "getPosition" -> slotIndex;
                            case "getName" -> "Clip " + (slotIndex + 1);
                            case "hasContent" -> slotState.hasContent;
                            case "isPlaying" -> slotState.playing;
                            case "isRecording" -> slotState.recording;
                            case "isPlayingQueued" -> slotState.playingQueued;
                            case "isRecordingQueued" -> slotState.recordingQueued;
                            case "isStopQueued" -> slotState.stopQueued;
                            case "getColor" -> ColorEx.BLUE;
                            case "select" -> { slotState.selected = true; yield null; }
                            case "launch" -> { slotState.launches++; slotState.playing = true; this.trackPlaying[index] = true; yield null; }
                            case "launchImmediately" -> { slotState.immediateLaunches++; slotState.launchedImmediately = true; slotState.playing = true; this.trackPlaying[index] = true; yield null; }
                            case "testAndClearLaunchedImmediately" -> { final boolean value = slotState.launchedImmediately; slotState.launchedImmediately = false; yield value; }
                            case "startRecording" -> { slotState.recordings++; slotState.recording = true; slotState.hasContent = true; this.trackPlaying[index] = true; yield null; }
                            case "remove" -> { slotState.removals++; slotState.hasContent = false; slotState.playing = false; slotState.recording = false; yield null; }
                            case "duplicate" -> { slotState.hasContent = true; yield null; }
                            case "paste" -> { slotState.pastes++; slotState.hasContent = true; yield null; }
                            case "setColor" -> null;
                            default -> defaultValue (m.getReturnType (), m.getGenericReturnType ());
                        });
                }
                this.slotBanks[index] = (ISlotBank) Proxy.newProxyInstance (
                    ISlotBank.class.getClassLoader (), new Class<?> [] { ISlotBank.class },
                    (p, m, a) -> switch (m.getName ())
                    {
                        case "getPageSize", "getItemCount", "size" -> 8;
                        case "getItem" -> slotItems[Math.max (0, Math.min (7, (int) a[0]))];
                        case "getSelectedItem" -> Optional.of (slotItems[0]);
                        case "getEmptySlot" -> {
                            final int start = Math.max (0, Math.min (7, (int) a[0]));
                            ISlot empty = null;
                            for (int offset = 0; offset < 8; offset++)
                            {
                                final ISlot candidate = slotItems[(start + offset) % 8];
                                if (!candidate.hasContent ()) { empty = candidate; break; }
                            }
                            yield Optional.ofNullable (empty);
                        }
                        default -> defaultValue (m.getReturnType (), m.getGenericReturnType ());
                    });
                final ISendBank sendBank = (ISendBank) Proxy.newProxyInstance (
                    ISendBank.class.getClassLoader (), new Class<?> [] { ISendBank.class },
                    (p, m, a) -> switch (m.getName ())
                    {
                        case "getPageSize", "getItemCount", "size" -> 4;
                        case "getItem" -> sendItems[Math.max (0, Math.min (3, (int) a[0]))];
                        case "getSelectedItem" -> Optional.of (sendItems[0]);
                        default -> defaultValue (m.getReturnType (), m.getGenericReturnType ());
                    });
                this.tracks[i] = (ITrack) Proxy.newProxyInstance (
                    ITrack.class.getClassLoader (), new Class<?> [] { ITrack.class },
                    (p, m, a) -> switch (m.getName ())
                    {
                        case "doesExist", "isActivated", "canHoldNotes", "canHoldAudioData" -> true;
                        case "getIndex", "getPosition" -> index;
                        case "getName" -> a == null || a.length == 0 ? "Virtual Track " + (index + 1)
                            : ("Virtual Track " + (index + 1)).substring (0, Math.min (("Virtual Track " + (index + 1)).length (), (int) a[0]));
                        case "isSelected" -> this.selectedTrack == index;
                        case "select" -> { this.selectedTrack = index; yield null; }
                        case "getVolumeParameter" -> this.volumes[index].parameter;
                        case "getPanParameter" -> this.pans[index].parameter;
                        case "getVolume", "getModulatedVolume" -> this.volumes[index].value;
                        case "getPan", "getModulatedPan" -> this.pans[index].value;
                        case "getVolumeStr" -> Integer.toString (this.volumes[index].value);
                        case "getPanStr" -> Integer.toString (this.pans[index].value);
                        case "getSendBank" -> sendBank;
                        case "getColor" -> ColorEx.BLUE;
                        case "isMute" -> this.muted[index];
                        case "setMute" -> { this.muted[index] = (boolean) a[0]; yield null; }
                        case "toggleMute" -> { this.muted[index] = !this.muted[index]; yield null; }
                        case "isSolo" -> this.solo[index];
                        case "setSolo" -> { this.solo[index] = (boolean) a[0]; yield null; }
                        case "toggleSolo" -> { this.solo[index] = !this.solo[index]; yield null; }
                        case "isGroup", "isGroupExpanded", "hasParent", "isMonitor", "isAutoMonitor", "hasDrumDevice" -> false;
                        case "isRecArm" -> this.recArmed[index];
                        case "setRecArm" -> { this.recArmed[index] = (boolean) a[0]; yield null; }
                        case "toggleRecArm" -> { this.recArmed[index] = !this.recArmed[index]; yield null; }
                        case "isPlaying" -> this.trackPlaying[index];
                        case "stop" -> { this.trackPlaying[index] = false; for (final SlotState slot : this.slotStates[index]) { slot.playing = false; slot.recording = false; } yield null; }
                        case "returnToArrangement" -> { this.trackPlaying[index] = false; yield null; }
                        // A track owns an eight-slot scene page. The model-level scene bank
                        // remains a separate 64-scene bank used for scene navigation.
                        case "getSceneBank" -> sceneBankProxy ();
                        case "getSlotBank" -> this.slotBanks[index];
                        case "getVu", "getVuLeft", "getVuRight", "getVuPeakLeft", "getVuPeakRight" -> 0;
                        default -> defaultValue (m.getReturnType (), m.getGenericReturnType ());
                    });
            }
        }

        ITrack track (final int index) { return this.tracks[index]; }
        ISceneBank sceneBank () { return this.sceneBank; }
        SlotState slot (final int track, final int index) { return this.slotStates[track][index]; }
        int sceneLaunchCount (final int index) { return this.sceneLaunches[index]; }
        int selectedScene () { return this.selectedScene; }
        int totalPastes ()
        {
            int count = 0;
            for (final SlotState [] track : this.slotStates)
                for (final SlotState slot : track)
                    count += slot.pastes;
            return count;
        }
        private void trackPlayingStopAll ()
        {
            for (int track = 0; track < this.trackPlaying.length; track++)
            {
                this.trackPlaying[track] = false;
                for (final SlotState slot : this.slotStates[track])
                { slot.playing = false; slot.recording = false; }
            }
        }
        ParameterState volume (final int index) { return this.volumes[index]; }
        ParameterState pan (final int index) { return this.pans[index]; }
        ParameterState send (final int track, final int index) { return this.sends[track][index]; }
        boolean isMuted (final int index) { return this.muted[index]; }
        boolean isTrackPlaying (final int index) { return this.trackPlaying[index]; }
        void stopAll () { this.trackPlayingStopAll (); }
    }

    private static IDeviceMetadata deviceMetadata (final String name)
    {
        return (IDeviceMetadata) Proxy.newProxyInstance (IDeviceMetadata.class.getClassLoader (),
            new Class<?> [] { IDeviceMetadata.class }, (proxy, method, args) -> switch (method.getName ())
            {
                case "name" -> name;
                case "fullName" -> name;
                default -> defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
    }

    private static ISettingsUI settingsUI ()
    {
        return (ISettingsUI) Proxy.newProxyInstance (ISettingsUI.class.getClassLoader (),
            new Class<?> [] { ISettingsUI.class }, (proxy, method, args) -> {
                if (method.getReturnType ().isInterface ())
                {
                    Object initial = args == null || args.length == 0 ? null : args[args.length - 1];
                    // Choose STOP for the Play button's pause behavior so the
                    // test has a deterministic start/stop transport contract.
                    if (method.getName ().equals ("getEnumSetting") && args != null
                            && args.length > 0 && "Behaviour on Pause".equals (args[0]))
                        initial = "Stop";
                    return settingProxy (method.getReturnType (), initial);
                }
                return defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
    }

    private static Object settingProxy (final Class<?> type, final Object initial)
    {
        final Object [] value = { initial };
        final List<IValueObserver<Object>> observers = new java.util.ArrayList<> ();
        return Proxy.newProxyInstance (type.getClassLoader (), new Class<?> [] { type },
            (proxy, method, args) -> {
                if (method.getName ().equals ("get") || method.getName ().equals ("getValue"))
                    return value[0] == null ? defaultValue (method.getReturnType (), method.getGenericReturnType ()) : value[0];
                if (method.getName ().equals ("addValueObserver"))
                {
                    @SuppressWarnings ("unchecked")
                    final IValueObserver<Object> observer = (IValueObserver<Object>) args[0];
                    observers.add (observer);
                    observer.update (value[0]);
                    return null;
                }
                if (method.getName ().equals ("set") || method.getName ().equals ("setValue"))
                {
                    if (args != null && args.length > 0)
                    {
                        value[0] = args[0];
                        observers.forEach (observer -> observer.update (value[0]));
                    }
                    return null;
                }
                return defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
    }

    private static IHwSurfaceFactory surfaceFactory (final VirtualPush1MidiBench midi, final State state)
    {
        final List<IHwLight> lights = new java.util.ArrayList<> ();
        return (IHwSurfaceFactory) Proxy.newProxyInstance (IHwSurfaceFactory.class.getClassLoader (),
            new Class<?> [] { IHwSurfaceFactory.class }, (proxy, method, args) -> switch (method.getName ())
            {
                case "createButton" -> buttonProxy (midi, state);
                case "createRelativeKnob" -> continuousProxy (IHwRelativeKnob.class, midi);
                case "createFader" -> continuousProxy (IHwFader.class, midi);
                case "createAbsoluteKnob" -> continuousProxy (de.mossgrabers.framework.controller.hardware.IHwAbsoluteKnob.class, midi);
                case "createLight" -> {
                    final IHwLight light = lightProxy (args);
                    lightsCreated++;
                    lights.add (light);
                    yield light;
                }
                case "flush" -> {
                    lights.forEach (IHwLight::update);
                    yield null;
                }
                default -> defaultValue (method.getReturnType (), method.getGenericReturnType ());
            });
    }

    private static IHwLight lightProxy (final Object [] args)
    {
        if (args[2] instanceof IntSupplier supplier && args[3] instanceof IntConsumer consumer)
        {
            final int [] last = { Integer.MIN_VALUE };
            return (IHwLight) Proxy.newProxyInstance (IHwLight.class.getClassLoader (),
                new Class<?> [] { IHwLight.class }, (proxy, method, callArgs) -> {
                    switch (method.getName ())
                    {
                        case "update":
                            lightsUpdated++;
                            final int value = supplier.getAsInt ();
                            if (value != last[0])
                            {
                                last[0] = value;
                                consumer.accept (value);
                            }
                            return null;
                        case "forceFlush": last[0] = Integer.MIN_VALUE; return null;
                        case "turnOff": last[0] = 0; consumer.accept (0); return null;
                        default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                    }
                });
        }
        if (args[2] instanceof Supplier<?> supplier && args[3] instanceof Consumer<?> consumer)
            return (IHwLight) Proxy.newProxyInstance (IHwLight.class.getClassLoader (),
                new Class<?> [] { IHwLight.class }, (proxy, method, callArgs) -> {
                    if (method.getName ().equals ("update"))
                    {
                        @SuppressWarnings ("unchecked")
                        final Consumer<Object> output = (Consumer<Object>) consumer;
                        output.accept (supplier.get ());
                    }
                    return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                });
        return (IHwLight) defaultValue (IHwLight.class, IHwLight.class);
    }

    private static IHwButton buttonProxy (final VirtualPush1MidiBench midi, final State state)
    {
        final TriggerCommand [] command = { null };
        final boolean [] pressed = { false };
        final boolean [] longPressed = { false };
        final boolean [] consumed = { false };
        final int [] velocity = { 0 };
        final long [] pressedAt = { -1 };
        final IHwLight [] light = { null };
        final IHwButton [] self = new IHwButton [1];
        // DrivenByMoss AbstractHwButton uses a 300 ms TimeoutOptimizer. The
        // virtual host advances this deadline deterministically without
        // running TimeoutOptimizer's real wall-clock calibration callbacks.
        state.buttonTimers.add (() -> {
            if (pressed[0] && !longPressed[0] && pressedAt[0] >= 0
                    && state.virtualTimeMillis - pressedAt[0] >= 300)
            {
                longPressed[0] = true;
                if (command[0] != null)
                    command[0].execute (ButtonEvent.LONG, velocity[0]);
            }
        });
        self[0] = (IHwButton) Proxy.newProxyInstance (IHwButton.class.getClassLoader (),
            new Class<?> [] { IHwButton.class }, (proxy, method, args) -> {
                switch (method.getName ())
                {
                    case "bind":
                        if (args[0] instanceof TriggerCommand trigger) command[0] = trigger;
                        else if (args[0] instanceof IMidiInput input)
                        {
                            final BindType bindType = (BindType) args[1];
                            final int channel = (int) args[2];
                            final int control = (int) args[3];
                            if (args.length > 4)
                                input.bind (self[0], bindType, channel, control, (int) args[4]);
                            else
                                input.bind (self[0], bindType, channel, control);
                        }
                        return null;
                    case "trigger":
                        final ButtonEvent event = args == null || args.length == 0 ? ButtonEvent.DOWN : (ButtonEvent) args[0];
                        final double amount = args != null && args.length > 1 ? (double) args[1] : 1.0;
                        if (event == ButtonEvent.DOWN)
                        {
                            pressed[0] = true;
                            longPressed[0] = false;
                            consumed[0] = false;
                            pressedAt[0] = state.virtualTimeMillis;
                            velocity[0] = (int) (amount * 127.0);
                        }
                        else if (event == ButtonEvent.LONG)
                        {
                            pressed[0] = true;
                            longPressed[0] = true;
                            velocity[0] = (int) (amount * 127.0);
                        }
                        else if (event == ButtonEvent.UP)
                        {
                            pressed[0] = false;
                            longPressed[0] = false;
                            pressedAt[0] = -1;
                            if (command[0] != null && !consumed[0])
                                command[0].execute (event, 0);
                            consumed[0] = false;
                            return null;
                        }
                        if (command[0] != null) command[0].execute (event, velocity[0]);
                        return null;
                    case "getCommand": return command[0];
                    case "isPressed": return pressed[0];
                    case "isLongPressed": return longPressed[0];
                    case "getPressedVelocity": return velocity[0];
                    case "setConsumed": consumed[0] = true; return null;
                    case "isConsumed": return consumed[0];
                    case "clearState": pressed[0] = false; longPressed[0] = false; consumed[0] = false; return null;
                    case "addLight": light[0] = (IHwLight) args[0]; return null;
                    case "getLight": return light[0];
                    case "isBound": return command[0] != null;
                    case "toString": return "Virtual Push hardware button";
                    default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                }
            });
        return self[0];
    }

    private static <T> T continuousProxy (final Class<T> type, final VirtualPush1MidiBench midi)
    {
        final ContinuousCommand [] command = { null };
        final IParameter [] parameter = { null };
        final TriggerCommand [] touch = { null };
        final PitchbendCommand [] pitchbend = { null };
        return type.cast (Proxy.newProxyInstance (type.getClassLoader (), new Class<?> [] { type },
            (proxy, method, args) -> {
                switch (method.getName ())
                {
                    case "bind":
                        if (args[0] instanceof ContinuousCommand continuous) { command[0] = continuous; parameter[0] = null; }
                        else if (args[0] instanceof PitchbendCommand bend) pitchbend[0] = bend;
                        else if (args[0] == null || args[0] instanceof IParameter)
                        {
                            // HwRelativeKnobImpl keeps the command binding but
                            // switches its simple-parameter target independently.
                            // Prefer the active parameter while one is bound; when
                            // it is cleared, restore the still-registered command.
                            parameter[0] = (IParameter) args[0];
                        }
                        else if (args[0] instanceof IMidiInput input)
                        {
                            if (proxy instanceof IHwRelativeKnob knob)
                                input.bind (knob, (BindType) args[1], (int) args[2], (int) args[3], RelativeEncoding.TWOS_COMPLEMENT);
                            else if (proxy instanceof IHwFader fader)
                                input.bind (fader, (BindType) args[1], (int) args[2], (int) args[3]);
                        }
                        return null;
                    case "bindTouch":
                        touch[0] = (TriggerCommand) args[0];
                        if (args[1] instanceof IMidiInput input)
                        {
                            if (proxy instanceof IHwRelativeKnob knob)
                                input.bindTouch (knob, (BindType) args[2], (int) args[3], (int) args[4]);
                            else if (proxy instanceof IHwFader fader)
                                input.bindTouch (fader, (BindType) args[2], (int) args[3], (int) args[4]);
                        }
                        return null;
                    case "getCommand": return command[0];
                    case "getTouchCommand": return touch[0];
                    case "getPitchbendCommand": return pitchbend[0];
                    case "triggerTouch":
                        if (touch[0] != null)
                            touch[0].execute ((boolean) args[0] ? ButtonEvent.DOWN : ButtonEvent.UP, (boolean) args[0] ? 127 : 0);
                        return null;
                    case "handleValue":
                        final double relative = (double) args[0] * 61.0;
                        final int steps = (int) (relative > 0 ? Math.ceil (relative) : Math.floor (relative));
                        final int encoded = steps < 0 ? steps + 128 : steps;
                        if (parameter[0] != null)
                            parameter[0].changeValue (encoded);
                        else if (command[0] != null)
                            command[0].execute (encoded);
                        return null;
                    case "isTouched": case "isLongTouched": case "shouldAdaptSensitivity": return false;
                    case "toString": return "Virtual Push continuous control";
                    default: return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                }
            }));
    }

    /**
     * Fail closed for the three top-level API-17 collaborators that represent
     * the real host/model boundary. A Java-default response can otherwise
     * make an unimplemented host contract look like a legitimate empty state.
     * Smaller leaf proxies retain their deliberate defaults until they have
     * their own explicit contract inventory.
     */
    private static Object unmodeledApi17Call (final Object proxy, final java.lang.reflect.Method method, final Object [] args)
    {
        if (method.getDeclaringClass () == Object.class)
            return switch (method.getName ())
            {
                case "toString" -> "Virtual API-17 proxy for " + method.getDeclaringClass ().getName ();
                case "hashCode" -> System.identityHashCode (proxy);
                case "equals" -> Boolean.valueOf (args != null && args.length == 1 && args[0] == proxy);
                default -> throw new AssertionError ("Unexpected Object method: " + method);
            };
        throw new AssertionError ("Unmodeled Bitwig API-17 call: " + method.toGenericString ()
            + " arguments=" + Arrays.deepToString (args));
    }

    private static Object defaultValue (final Class<?> type, final Type genericType)
    {
        if (returnNullForLayerItems && type == de.mossgrabers.framework.daw.data.ILayer.class)
            return null;
        if (type == void.class) return null;
        if (type == boolean.class) return false;
        if (type == byte.class) return (byte) 0;
        if (type == short.class) return (short) 0;
        if (type == int.class) return 0;
        if (type == long.class) return 0L;
        if (type == float.class) return 0F;
        if (type == double.class) return 0D;
        if (type == char.class) return (char) 0;
        if (type == String.class) return "";
        if (type == Optional.class) return Optional.empty ();
        if (type == List.class || type == Collection.class) return List.of ();
        if (type == Set.class) return Set.of ();
        if (type == Map.class) return Map.of ();
        if (type.isArray ()) return Array.newInstance (type.getComponentType (), 0);
        if (type.isEnum ())
        {
            final Object [] constants = type.getEnumConstants ();
            return constants.length == 0 ? null : constants[0];
        }
        if (type.isInterface ())
            return Proxy.newProxyInstance (type.getClassLoader (), new Class<?> [] { type },
                (proxy, method, args) -> {
                    if (method.getName ().equals ("getPageSize") || method.getName ().equals ("size"))
                        return 8;
                    if (method.getName ().equals ("getSelectedItem"))
                        return Optional.empty ();
                    return defaultValue (method.getReturnType (), method.getGenericReturnType ());
                });
        return null;
    }

    /** Advance hardware-button time and deliver any elapsed 300 ms long-press deadlines. */
    private static void advanceButtonTime (final State state, final long milliseconds)
    {
        if (milliseconds < 0)
            throw new IllegalArgumentException ("Virtual time cannot move backwards");
        state.virtualTimeMillis += milliseconds;
        for (final Runnable timer: List.copyOf (state.buttonTimers))
            timer.run ();
    }

    /** Run only tasks for the requested virtual delay (1 ms flush or 100 ms test tick). */
    private static void drainScheduled (final State state, final long delay)
    {
        int steps = 0;
        while (steps++ < 100000)
        {
            ScheduledTask next = null;
            final Iterator<ScheduledTask> iterator = state.scheduled.iterator ();
            while (iterator.hasNext ())
            {
                final ScheduledTask candidate = iterator.next ();
                if (candidate.delay () == delay)
                {
                    next = candidate;
                    iterator.remove ();
                    break;
                }
            }
            if (next == null)
                return;
            next.task ().run ();
        }
        throw new AssertionError ("Virtual Bitwig scheduler exceeded 100000 tasks at delay " + delay);
    }

    private static void requireAction (final String action, final String message)
    {
        require (MODEL_ACTIONS.contains (action), message + "; observed model calls: " + MODEL_ACTIONS);
    }

    private static void assertSequencerNotes (final SequencerView view, final MusicalModel model,
        final int [] expected, final String label)
    {
        for (int row = 0; row < expected.length; row++)
        {
            final int padNote = 36 + row * 8;
            view.onGridNote (padNote, 100);
            view.onGridNote (padNote, 0);
            require (model.lastToggle ().getNote () == expected[row],
                label + " row " + row + " mapped to MIDI note " + model.lastToggle ().getNote ()
                    + " instead of " + expected[row]);
        }
    }

    private static void requireButtonMidiDelivery (final VirtualPush1MidiBench midi,
        final int control, final String label)
    {
        final int before = midi.getDispatchedButtonEvents ();
        midi.device ().tapButton (control);
        final int dispatched = midi.getDispatchedButtonEvents () - before;
        require (dispatched == 2, label + " did not dispatch exactly DOWN+UP through production MIDI bindings; got " + dispatched);
    }

    private static Set<Integer> midiNotePitches (final int [][] events, final boolean noteOn)
    {
        final Set<Integer> pitches = new java.util.HashSet<> ();
        for (final int [] event: events)
        {
            if (event.length < 3 || (event[0] & 0xF0) != MidiConstants.CMD_NOTE_ON)
                continue;
            if ((event[2] > 0) == noteOn)
                pitches.add (Integer.valueOf (event[1]));
        }
        return pitches;
    }


    private static void require (final boolean condition, final String message)
    {
        if (!condition) throw new AssertionError (message);
    }
}
