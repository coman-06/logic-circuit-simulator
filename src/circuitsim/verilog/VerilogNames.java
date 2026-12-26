/*
    File: VerilogNames.java

    Date          Author        Changes
    2026-12-24    Darian Coman  Created
*/

package circuitsim.verilog;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Chooses names that are allowed in Verilog. A name must not be a word of the language, must not start with a digit and
 * must not be used twice in the same module.
 *
 * @author Darian Coman
 * @version 3.0
 **/
class VerilogNames {

    /** The words of Verilog and SystemVerilog that cannot be names. **/
    private static final Set<String> RESERVED = new HashSet<String>(Arrays.asList((
            "always and assign automatic begin buf bufif0 bufif1 case casex casez cell cmos config deassign default "
            + "defparam design disable edge else end endcase endconfig endfunction endgenerate endmodule endprimitive "
            + "endspecify endtable endtask event for force forever fork function generate genvar highz0 highz1 if "
            + "ifnone incdir include initial inout input instance integer join large liblist library localparam "
            + "macromodule medium module nand negedge nmos nor noshowcancelled not notif0 notif1 or output parameter "
            + "pmos posedge primitive pull0 pull1 pulldown pullup pulsestyle_ondetect pulsestyle_onevent rcmos real "
            + "realtime reg release repeat rnmos rpmos rtran rtranif0 rtranif1 scalared showcancelled signed small "
            + "specify specparam strong0 strong1 supply0 supply1 table task time tran tranif0 tranif1 tri tri0 tri1 "
            + "triand trior trireg unsigned use uwire vectored wait wand weak0 weak1 while wire wor xnor xor "
            + "accept_on alias always_comb always_ff always_latch assert assume before bind bins binsof bit break "
            + "byte chandle checker class clocking const constraint context continue cover covergroup coverpoint "
            + "cross dist do endchecker endclass endclocking endgroup endinterface endpackage endprogram endproperty "
            + "endsequence enum eventually expect export extends extern final first_match foreach forkjoin global iff "
            + "ignore_bins illegal_bins implements implies import inside int interconnect interface intersect "
            + "join_any join_none let local logic longint matches modport nettype new nexttime null package packed "
            + "priority program property protected pure rand randc randcase randsequence ref reject_on restrict "
            + "return s_always s_eventually s_nexttime s_until s_until_with sequence shortint shortreal soft solve "
            + "static string strong struct super sync_accept_on sync_reject_on tagged this throughout timeprecision "
            + "timeunit type typedef union unique unique0 until until_with untyped var virtual void wait_order weak "
            + "wildcard with within").split(" ")));

    /** The names that are already used. **/
    private final Set<String> used = new HashSet<String>();

    /**
     * Creates a name. If the wanted name is not possible, it is changed as little as possible.
     *
     * @param wanted the wanted name, with only letters, digits and _
     * @return a name that was not used before
     **/
    String create(String wanted) {
        String start = Character.isDigit(wanted.charAt(0)) || RESERVED.contains(wanted) ? "n_" + wanted : wanted;
        String name = start;
        for (int number = 2; !used.add(name); number++) {
            name = start + "_" + number;
        }
        return name;
    }
}
