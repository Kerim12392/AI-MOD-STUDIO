extends Node2D

## Tap to move and collect all the energy orbs before the timer reaches zero.
var player_position: Vector2
var move_target: Vector2
var player_speed := 390.0
var orbs: Array[Vector2] = []
var score := 0
var time_left := 60.0
var game_over := false
var studio_menu: CanvasLayer

func _ready() -> void:
    var size := get_viewport_rect().size
    player_position = size * 0.5
    move_target = player_position
    _spawn_orbs()
    studio_menu = preload("res://scripts/studio_mod_menu.gd").new()
    add_child(studio_menu)
    queue_redraw()

func _spawn_orbs() -> void:
    var size := get_viewport_rect().size
    orbs.clear()
    for i in range(8):
        var x := randf_range(55.0, max(60.0, size.x - 55.0))
        var y := randf_range(170.0, max(180.0, size.y - 80.0))
        orbs.append(Vector2(x, y))

func _process(delta: float) -> void:
    if not game_over:
        time_left = maxf(0.0, time_left - delta)
        player_position = player_position.move_toward(move_target, player_speed * delta)
        for i in range(orbs.size() - 1, -1, -1):
            if player_position.distance_to(orbs[i]) < 43.0:
                orbs.remove_at(i)
                score += 1
        if orbs.is_empty() or time_left <= 0.0:
            game_over = true
    queue_redraw()

func _input(event: InputEvent) -> void:
    if event is InputEventScreenTouch and event.pressed:
        _handle_tap(event.position)
    elif event is InputEventMouseButton and event.pressed and event.button_index == MOUSE_BUTTON_LEFT:
        _handle_tap(event.position)

func _handle_tap(point: Vector2) -> void:
    if game_over:
        _reset_game()
        return
    if point.y > 105.0:
        move_target = point.clamp(Vector2(24, 120), get_viewport_rect().size - Vector2(24, 24))

func _reset_game() -> void:
    score = 0
    time_left = 60.0
    game_over = false
    player_position = get_viewport_rect().size * 0.5
    move_target = player_position
    _spawn_orbs()

func _draw() -> void:
    var size := get_viewport_rect().size
    draw_rect(Rect2(Vector2.ZERO, size), Color("#100d1a"))
    for x in range(0, int(size.x), 48):
        for y in range(0, int(size.y), 48):
            draw_rect(Rect2(Vector2(x, y), Vector2(46, 46)), Color("#171226"), false, 1.0)
    draw_string(ThemeDB.fallback_font, Vector2(22, 48), "NEON ORB RUN", HORIZONTAL_ALIGNMENT_LEFT, -1, 25, Color("#e7d6ff"))
    draw_string(ThemeDB.fallback_font, Vector2(22, 82), "Orbs: %d / 8     Time: %d" % [score, int(ceil(time_left))], HORIZONTAL_ALIGNMENT_LEFT, -1, 17, Color.WHITE)
    for orb in orbs:
        draw_circle(orb, 13.0, Color("#ffd36e"))
        draw_circle(orb, 6.0, Color("#fff2c4"))
    draw_circle(move_target, 10.0, Color("#9870d8"))
    draw_circle(player_position, 23.0, Color("#b88cff"))
    draw_arc(player_position, 29.0, 0.0, TAU, 40, Color("#e6d2ff"), 3.0)
    draw_string(ThemeDB.fallback_font, Vector2(22, size.y - 25), "Tap anywhere to move · collect every orb", HORIZONTAL_ALIGNMENT_LEFT, -1, 14, Color("#b7a9cc"))
    if game_over:
        draw_rect(Rect2(Vector2.ZERO, size), Color(0, 0, 0, 0.65))
        var message := "YOU WIN!" if orbs.is_empty() else "TIME UP"
        draw_string(ThemeDB.fallback_font, size * 0.5 + Vector2(-90, 0), message, HORIZONTAL_ALIGNMENT_LEFT, 220, 30, Color.WHITE)
        draw_string(ThemeDB.fallback_font, size * 0.5 + Vector2(-130, 45), "Tap to play again", HORIZONTAL_ALIGNMENT_LEFT, 260, 18, Color("#d8c6ff"))
