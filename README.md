# Logic Circuit Simulator

A desktop application for building digital logic circuits and watching them work, written in Java 8 and Swing.
Place gates, memories and buses on a board, connect them, and see every value change tick by tick.

![An 8-bit arithmetic unit in the simulator](docs/screenshots/31-alu.png)

## Features

- **Components:** gates with 2 to 4 inputs, switches, buttons, clocks, LEDs, displays, flip-flops, registers, counters,
  RAM, ROM, adders and multiplexers
- **Buses:** one wire carries up to 16 bits, and the gates work on all the bits at once
- **Blocks:** save a circuit as one component, use it in other circuits and look inside while it runs
- **Analysis:** truth tables, a timing diagram and the simplified formulas of a circuit (Quine-McCluskey)
- **Circuit from a formula:** write `SUM = A ^ B` and the circuit is built and arranged on the board
- **Verilog export:** every circuit becomes a module, and every kind of block is written once
- **Challenges:** 12 puzzles, such as XOR from NAND gates, checked automatically
- **Editing:** unlimited undo and redo, group selection, copy and paste, zoom
- **AI assistant (optional):** builds, explains or repairs a circuit from a request in plain words. The model works through
  tools on a copy of the circuit, the simulator calculates the truth table, and nothing changes until you press Apply

| Light show: a counter reads a ROM | A challenge: XOR from four NAND gates |
|---|---|
| ![A counter, a ROM and eight LEDs](docs/screenshots/33-light-show.png) | ![A solved challenge](docs/screenshots/40-challenge.png) |

![The timing diagram of a counter](docs/screenshots/35-timing-diagram.png)

## Run it

You need Windows with PowerShell and JDK 21. The build script uses the JDK in `JAVA_HOME`; to use another one,
set its folder first:

```powershell
$env:CIRCUITSIM_JDK = "C:\path\to\jdk"
```

Then, in the project folder:

```powershell
.\build.ps1 libs    # once: downloads the library of the assistant from Maven Central (65 MB)
.\build.ps1 run     # compiles and starts the application
.\build.ps1 test    # runs the unit tests
.\build.ps1 jar     # builds build\LogicCircuitSimulator.jar, which runs on Java 8 or newer
```

If PowerShell does not allow scripts, use `powershell -ExecutionPolicy Bypass -File .\build.ps1 run`.

Open **Examples > ALU** or **Examples > Light Show** and press **Run** for a first look.

### The assistant

The assistant uses the Claude API, so it needs your own API key and every question is paid from your credit. Press F4 and
write the key in the window (it is kept only until the program closes), or set the environment variable
`ANTHROPIC_API_KEY`. Everything else works without a key and without internet.

## How it works

A tick has two phases. First every component calculates its next outputs from the current inputs, then all of them publish
the new values at the same time. The result does not depend on the order of the components, each gate has a delay of one
tick, and circuits with feedback, such as latches, work without special cases.

| Package | Contents |
|---|---|
| `model` | Components, pins, wires and the circuit, without any Swing |
| `sim` | The simulator, the truth tables and the recorded signals |
| `logic` | Formula parser, minimizer, circuit builder and automatic layout |
| `edit` | Every change as a command, for undo and redo |
| `io` | Circuit files and saved sessions |
| `verilog` | The export |
| `challenge` | The puzzles and their checker |
| `assistant` | The agent loop, its tools and the connection to the Claude API |
| `gui` | The window, the board and the dialogs |

Design patterns used: Command (undo), Composite (blocks and grouped changes), Observer (model to window), Template Method
(clocked parts) and Strategy (the tools of the assistant).

Circuits are saved as readable text:

```
COMPONENT SWITCH A 60 80
COMPONENT SWITCH B 60 220
COMPONENT XOR x1 220 80
COMPONENT LED SUM 400 100
WIRE A.out0 x1.in0
WIRE B.out0 x1.in1
WIRE x1.out0 SUM.in0
```

## Tests

There are 96 JUnit tests. Many of them check a rule on hundreds of random circuits, for example that a block behaves
exactly like its gates, or that a simplified formula has the same truth table as the circuit.

The exported Verilog is checked by a small Verilog simulator written for the tests. The assistant is tested against a
local server that answers in the format of the API.

## Documentation

- [Full documentation and user manual](docs/Logic%20Circuit%20Simulator.docx) (Word)
- [Class diagram](docs/class-diagram.drawio) (draw.io), also as [images](docs/diagrams)

## Author

Darian Coman
