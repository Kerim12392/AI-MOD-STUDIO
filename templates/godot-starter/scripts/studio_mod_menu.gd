extends CanvasLayer
## Safe settings panel example for this project only.
var panel: PanelContainer
var fps_label: Label
var show_fps := true
var opened := false

func _ready() -> void:
    var toggle := Button.new()
    toggle.text = "STUDIO ⚙"
    toggle.position = Vector2(18, 112)
    toggle.size = Vector2(142, 48)
    toggle.pressed.connect(_toggle)
    add_child(toggle)

    panel = PanelContainer.new()
    panel.position = Vector2(18, 172)
    panel.size = Vector2(300, 245)
    add_child(panel)
    var column := VBoxContainer.new()
    panel.add_child(column)

    var title := Label.new()
    title.text = "Game settings"
    column.add_child(title)
    var volume_label := Label.new()
    volume_label.text = "Master volume"
    column.add_child(volume_label)
    var volume := HSlider.new()
    volume.min_value = 0.0
    volume.max_value = 1.0
    volume.value = 0.8
    volume.value_changed.connect(_set_volume)
    column.add_child(volume)

    var fps_toggle := CheckButton.new()
    fps_toggle.text = "Show FPS"
    fps_toggle.button_pressed = true
    fps_toggle.toggled.connect(_set_fps_visible)
    column.add_child(fps_toggle)
    fps_label = Label.new()
    column.add_child(fps_label)

    var close_button := Button.new()
    close_button.text = "Close"
    close_button.pressed.connect(_toggle)
    column.add_child(close_button)
    panel.visible = false

func _process(_delta: float) -> void:
    fps_label.visible = show_fps and opened
    if fps_label.visible:
        fps_label.text = "FPS: %d" % Engine.get_frames_per_second()

func _toggle() -> void:
    opened = not opened
    panel.visible = opened

func _set_volume(value: float) -> void:
    AudioServer.set_bus_volume_db(0, linear_to_db(maxf(value, 0.001)))

func _set_fps_visible(enabled: bool) -> void:
    show_fps = enabled
